package com.aloha.service.impl;

import com.aloha.common.BusinessException;
import com.aloha.mapper.CoffeeBeanMapper;
import com.aloha.model.dto.CoffeeBeanCreateRequest;
import com.aloha.model.dto.CoffeeBeanPageQuery;
import com.aloha.model.dto.CoffeeBeanUpdateRequest;
import com.aloha.model.entity.CoffeeBean;
import com.aloha.model.vo.CoffeeBeanVO;
import com.aloha.service.CoffeeBeanService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.TimeUnit;

/**
 * 咖啡豆服务实现。
 * <p>
 * 核心规则：
 * <ul>
 *   <li><b>数据隔离</b> — 所有查询/修改/删除均校验 {@code userId}，只能操作自己的豆子</li>
 *   <li><b>逻辑删除</b> — MyBatis Plus {@code @TableLogic} 自动处理</li>
 *   <li><b>物理分页</b> — 列表查询走 {@link Page} + MySQL LIMIT，禁止内存分页</li>
 *   <li><b>归档</b> — 归档后不可编辑/删除/克隆，list 不可见，需先还原</li>
 *   <li><b>缓存</b> — Cache Aside 模式，写操作后精准失效，版本号批量淘汰列表缓存</li>
 * </ul>
 *
 * <h3>缓存设计</h3>
 * <pre>
 * 单条缓存：aloha:coffee-bean:{userId}:{id}          TTL=1h    写操作精准删除
 * 空值缓存：aloha:coffee-bean:{userId}:{id}          TTL=30s   防穿透，值=__NULL__
 * 列表缓存：aloha:coffee-bean:page:{userId}:v{ver}:{hash}  TTL=5min  版本号批量失效
 * 归档缓存：aloha:coffee-bean:archived:{userId}:v{ver}:{hash}  TTL=5min
 * 版本号：  aloha:coffee-bean:version:{userId}        升降级      写操作 INCR
 * </pre>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CoffeeBeanServiceImpl implements CoffeeBeanService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /** 单条缓存 TTL：1 小时 */
    private static final Duration SINGLE_TTL = Duration.ofHours(1);
    /** 列表缓存 TTL：5 分钟 */
    private static final Duration LIST_TTL = Duration.ofMinutes(5);
    /** 空值标记，防缓存穿透 */
    private static final String NULL_MARKER = "__NULL__";
    /** 空值缓存 TTL：30 秒 */
    private static final Duration NULL_TTL = Duration.ofSeconds(30);

    private final CoffeeBeanMapper coffeeBeanMapper;
    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    // ==================== 查询（带缓存） ====================

    @Override
    public IPage<CoffeeBeanVO> page(Long userId, CoffeeBeanPageQuery query) {
        String cacheKey = buildPageCacheKey(userId, "page", query);
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            IPage<CoffeeBeanVO> result = deserializePage(cached);
            if (result != null) {
                log.debug("命中列表缓存: {}", cacheKey);
                return result;
            }
            log.warn("列表缓存反序列化失败，删除脏缓存并降级查库: {}", cacheKey);
            redisTemplate.delete(cacheKey);
        }
        Page<CoffeeBean> page = new Page<>(query.getPage(), query.getSize());
        Page<CoffeeBean> result = coffeeBeanMapper.selectPageWithFilter(page, userId, query);
        IPage<CoffeeBeanVO> voPage = result.convert(this::toVO);
        String json = serialize(voPage);
        if (json != null) {
            redisTemplate.opsForValue().set(cacheKey, json, LIST_TTL);
            log.debug("写入列表缓存: {}", cacheKey);
        }
        return voPage;
    }

    @Override
    public CoffeeBeanVO findById(Long userId, Long id) {
        String cacheKey = buildSingleKey(userId, id);
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            if (NULL_MARKER.equals(cached)) {
                log.debug("命中空值缓存: {}", cacheKey);
                throw new BusinessException("咖啡豆不存在");
            }
            CoffeeBeanVO vo = deserialize(cached, CoffeeBeanVO.class);
            if (vo != null) {
                log.debug("命中单条缓存: {}", cacheKey);
                return vo;
            }
            log.warn("单条缓存反序列化失败，删除脏缓存并降级查库: {}", cacheKey);
            redisTemplate.delete(cacheKey);
        }
        CoffeeBean bean;
        try {
            bean = getOwnedBean(userId, id);
        } catch (BusinessException e) {
            redisTemplate.opsForValue().set(cacheKey, NULL_MARKER, NULL_TTL);
            log.debug("写入空值缓存: {}", cacheKey);
            throw e;
        }
        CoffeeBeanVO vo = toVO(bean);
        String json = serialize(vo);
        if (json != null) {
            redisTemplate.opsForValue().set(cacheKey, json, SINGLE_TTL);
            log.debug("写入单条缓存: {}", cacheKey);
        }
        return vo;
    }

    @Override
    public IPage<CoffeeBeanVO> archivedPage(Long userId, CoffeeBeanPageQuery query) {
        String cacheKey = buildPageCacheKey(userId, "archived", query);
        String cached = redisTemplate.opsForValue().get(cacheKey);
        if (cached != null) {
            IPage<CoffeeBeanVO> result = deserializePage(cached);
            if (result != null) {
                log.debug("命中归档缓存: {}", cacheKey);
                return result;
            }
            log.warn("归档缓存反序列化失败，删除脏缓存并降级查库: {}", cacheKey);
            redisTemplate.delete(cacheKey);
        }
        Page<CoffeeBean> page = new Page<>(query.getPage(), query.getSize());
        Page<CoffeeBean> result = coffeeBeanMapper.selectArchivedPage(page, userId, query);
        IPage<CoffeeBeanVO> voPage = result.convert(this::toVO);
        String json = serialize(voPage);
        if (json != null) {
            redisTemplate.opsForValue().set(cacheKey, json, LIST_TTL);
            log.debug("写入归档缓存: {}", cacheKey);
        }
        return voPage;
    }

    // ==================== 写操作（含缓存失效） ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CoffeeBeanVO create(Long userId, CoffeeBeanCreateRequest request) {
        CoffeeBean bean = new CoffeeBean();
        bean.setUserId(userId);
        fillBean(bean, request);
        coffeeBeanMapper.insert(bean);
        invalidateListCache(userId);
        return toVO(bean);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CoffeeBeanVO update(Long userId, Long id, CoffeeBeanUpdateRequest request) {
        CoffeeBean bean = getOwnedBean(userId, id);
        checkNotArchived(bean);
        fillBean(bean, request);
        coffeeBeanMapper.updateById(bean);
        invalidateListCache(userId);
        deleteSingleCache(userId, id);
        return toVO(bean);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        CoffeeBean bean = getOwnedBean(userId, id);
        checkNotArchived(bean);
        coffeeBeanMapper.deleteById(id);
        invalidateListCache(userId);
        deleteSingleCache(userId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CoffeeBeanVO clone(Long userId, Long id) {
        CoffeeBean source = getOwnedBean(userId, id);
        checkNotArchived(source);
        CoffeeBean cloned = copyFields(source);
        cloned.setUserId(userId);
        cloned.setId(null);
        cloned.setCreateTime(null);
        cloned.setUpdateTime(null);
        cloned.setDeleted(null);
        cloned.setArchived(0);
        coffeeBeanMapper.insert(cloned);
        invalidateListCache(userId);
        return toVO(cloned);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archive(Long userId, Long id) {
        CoffeeBean bean = getOwnedBean(userId, id);
        bean.setArchived(1);
        coffeeBeanMapper.updateById(bean);
        invalidateListCache(userId);
        deleteSingleCache(userId, id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restore(Long userId, Long id) {
        CoffeeBean bean = getOwnedBean(userId, id);
        bean.setArchived(0);
        coffeeBeanMapper.updateById(bean);
        invalidateListCache(userId);
        deleteSingleCache(userId, id);
    }

    // ==================== 缓存工具方法 ====================

    /**
     * 构建列表缓存 Key。
     * 格式：aloha:coffee-bean:{type}:{userId}:v{version}:{queryHash}
     * <p>
     * 版本号机制：每个用户维护一个版本号，写操作 INCR 版本号，
     * 旧版本列表缓存自动不可达，由 TTL 自然淘汰，避免逐条扫描删除。
     */
    private String buildPageCacheKey(Long userId, String type, CoffeeBeanPageQuery query) {
        long version = getOrInitVersion(userId);
        String hash = query.getPage() + "_"
                + query.getSize() + "_"
                + (query.getKeyword() != null ? query.getKeyword() : "") + "_"
                + (query.getOrigin() != null ? query.getOrigin() : "") + "_"
                + (query.getProcess() != null ? query.getProcess() : "") + "_"
                + (query.getRoastLevel() != null ? query.getRoastLevel() : "") + "_"
                + (query.getIsSingleOrigin() != null ? query.getIsSingleOrigin() : "");
        return "aloha:coffee-bean:" + type + ":" + userId + ":v" + version + ":" + hash;
    }

    /** 获取用户版本号，不存在则初始化为 1。 */
    private long getOrInitVersion(Long userId) {
        String versionKey = "aloha:coffee-bean:version:" + userId;
        String value = redisTemplate.opsForValue().get(versionKey);
        if (value != null) {
            return Long.parseLong(value);
        }
        // 不存在时初始化，TTL 设长一些避免 key 泄露
        redisTemplate.opsForValue().setIfAbsent(versionKey, "1", Duration.ofHours(24));
        return 1L;
    }

    /**
     * 失效指定用户的所有列表缓存（版本号 +1）。
     * 注意：只 INCR 版本号，旧 key 由 TTL 自动过期，无需 KEYS/SCAN 遍历删除。
     */
    private void invalidateListCache(Long userId) {
        String versionKey = "aloha:coffee-bean:version:" + userId;
        Long newVersion = redisTemplate.opsForValue().increment(versionKey, 1);
        log.debug("用户 {} 列表缓存版本号更新为 v{}", userId, newVersion);
    }

    /** 构建单条缓存 Key。 */
    private String buildSingleKey(Long userId, Long id) {
        return "aloha:coffee-bean:" + userId + ":" + id;
    }

    /** 精准删除单条缓存（含空值标记）。 */
    private void deleteSingleCache(Long userId, Long id) {
        String key = buildSingleKey(userId, id);
        Boolean deleted = redisTemplate.delete(key);
        log.debug("删除单条缓存 {}: {}", key, deleted);
    }

    // ==================== 序列化 ====================

    private String serialize(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.error("缓存序列化失败", e);
            return null;
        }
    }

    private <T> T deserialize(String json, Class<T> clazz) {
        try {
            return objectMapper.readValue(json, clazz);
        } catch (Exception e) {
            log.error("缓存反序列化失败", e);
            return null;
        }
    }

    private IPage<CoffeeBeanVO> deserializePage(String json) {
        try {
            return objectMapper.readValue(json, new TypeReference<Page<CoffeeBeanVO>>() {});
        } catch (Exception e) {
            log.error("列表缓存反序列化失败", e);
            return null;
        }
    }

    // ==================== 复用方法 ====================

    /**
     * 获取属于当前用户的咖啡豆。
     */
    private CoffeeBean getOwnedBean(Long userId, Long id) {
        CoffeeBean bean = coffeeBeanMapper.selectById(id);
        if (bean == null || !bean.getUserId().equals(userId)) {
            throw new BusinessException("咖啡豆不存在");
        }
        return bean;
    }

    /**
     * 校验咖啡豆未归档，已归档则抛异常。
     */
    private void checkNotArchived(CoffeeBean bean) {
        if (bean.getArchived() != null && bean.getArchived() == 1) {
            throw new BusinessException("已归档的咖啡豆不允许此操作，请先还原");
        }
    }

    /**
     * 将 DTO 字段写入 Entity（创建和更新共用）。
     */
    private void fillBean(CoffeeBean bean, CoffeeBeanCreateRequest req) {
        bean.setName(req.getName());
        bean.setNetWeight(req.getNetWeight());
        bean.setPrice(req.getPrice());
        bean.setRoaster(req.getRoaster());
        bean.setEstate(req.getEstate());
        bean.setStation(req.getStation());
        bean.setRoastDate(req.getRoastDate());
        bean.setBestBefore(req.getBestBefore());
        bean.setIsSingleOrigin(req.getIsSingleOrigin());
        bean.setOrigin(req.getOrigin());
        bean.setProcess(req.getProcess());
        bean.setVariety(req.getVariety());
        bean.setRoastLevel(req.getRoastLevel());
        bean.setFlavorNotes(req.getFlavorNotes());
        bean.setRemark(req.getRemark());
    }

    /**
     * 复制咖啡豆业务字段（不含系统字段 id/userId/createTime/updateTime/deleted/archived）。
     */
    private CoffeeBean copyFields(CoffeeBean source) {
        CoffeeBean target = new CoffeeBean();
        target.setName(source.getName());
        target.setNetWeight(source.getNetWeight());
        target.setPrice(source.getPrice());
        target.setRoaster(source.getRoaster());
        target.setEstate(source.getEstate());
        target.setStation(source.getStation());
        target.setRoastDate(source.getRoastDate());
        target.setBestBefore(source.getBestBefore());
        target.setIsSingleOrigin(source.getIsSingleOrigin());
        target.setOrigin(source.getOrigin());
        target.setProcess(source.getProcess());
        target.setVariety(source.getVariety());
        target.setRoastLevel(source.getRoastLevel());
        target.setFlavorNotes(source.getFlavorNotes());
        target.setRemark(source.getRemark());
        return target;
    }

    /**
     * Entity → VO 转换。
     */
    private CoffeeBeanVO toVO(CoffeeBean bean) {
        return CoffeeBeanVO.builder()
                .id(bean.getId())
                .name(bean.getName())
                .netWeight(bean.getNetWeight())
                .price(bean.getPrice())
                .roaster(bean.getRoaster())
                .estate(bean.getEstate())
                .station(bean.getStation())
                .roastDate(bean.getRoastDate())
                .bestBefore(bean.getBestBefore())
                .isSingleOrigin(bean.getIsSingleOrigin())
                .origin(bean.getOrigin())
                .process(bean.getProcess())
                .variety(bean.getVariety())
                .roastLevel(bean.getRoastLevel())
                .flavorNotes(bean.getFlavorNotes())
                .remark(bean.getRemark())
                .createTime(bean.getCreateTime() != null ? bean.getCreateTime().format(DATE_FMT) : null)
                .updateTime(bean.getUpdateTime() != null ? bean.getUpdateTime().format(DATE_FMT) : null)
                .build();
    }
}
