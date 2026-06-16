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
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;

/**
 * 咖啡豆服务实现。
 * <p>
 * 核心规则：
 * <ul>
 *   <li><b>数据隔离</b> — 所有查询/修改/删除均校验 {@code userId}，只能操作自己的豆子</li>
 *   <li><b>逻辑删除</b> — MyBatis Plus {@code @TableLogic} 自动处理</li>
 *   <li><b>物理分页</b> — 列表查询走 {@link Page} + MySQL LIMIT，禁止内存分页</li>
 *   <li><b>归档</b> — 归档后不可编辑/删除/克隆，list 不可见，需先还原</li>
 * </ul>
 */
@Service
@RequiredArgsConstructor
public class CoffeeBeanServiceImpl implements CoffeeBeanService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final CoffeeBeanMapper coffeeBeanMapper;

    @Override
    public IPage<CoffeeBeanVO> page(Long userId, CoffeeBeanPageQuery query) {
        Page<CoffeeBean> page = new Page<>(query.getPage(), query.getSize());
        Page<CoffeeBean> result = coffeeBeanMapper.selectPageWithFilter(page, userId, query);
        return result.convert(this::toVO);
    }

    @Override
    public CoffeeBeanVO findById(Long userId, Long id) {
        CoffeeBean bean = getOwnedBean(userId, id);
        return toVO(bean);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CoffeeBeanVO create(Long userId, CoffeeBeanCreateRequest request) {
        CoffeeBean bean = new CoffeeBean();
        bean.setUserId(userId);
        fillBean(bean, request);
        coffeeBeanMapper.insert(bean);
        return toVO(bean);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CoffeeBeanVO update(Long userId, Long id, CoffeeBeanUpdateRequest request) {
        CoffeeBean bean = getOwnedBean(userId, id);
        checkNotArchived(bean);
        fillBean(bean, request);
        coffeeBeanMapper.updateById(bean);
        return toVO(bean);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        CoffeeBean bean = getOwnedBean(userId, id);
        checkNotArchived(bean);
        coffeeBeanMapper.deleteById(id);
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
        return toVO(cloned);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archive(Long userId, Long id) {
        CoffeeBean bean = getOwnedBean(userId, id);
        bean.setArchived(1);
        coffeeBeanMapper.updateById(bean);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restore(Long userId, Long id) {
        CoffeeBean bean = getOwnedBean(userId, id);
        bean.setArchived(0);
        coffeeBeanMapper.updateById(bean);
    }

    @Override
    public IPage<CoffeeBeanVO> archivedPage(Long userId, CoffeeBeanPageQuery query) {
        Page<CoffeeBean> page = new Page<>(query.getPage(), query.getSize());
        Page<CoffeeBean> result = coffeeBeanMapper.selectArchivedPage(page, userId, query);
        return result.convert(this::toVO);
    }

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
