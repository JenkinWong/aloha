package com.aloha.service.impl;

import com.aloha.common.BusinessException;
import com.aloha.mapper.DripperMapper;
import com.aloha.model.dto.DripperCreateRequest;
import com.aloha.model.dto.DripperPageQuery;
import com.aloha.model.dto.DripperSortRequest;
import com.aloha.model.dto.DripperUpdateRequest;
import com.aloha.model.entity.Dripper;
import com.aloha.model.vo.DripperVO;
import com.aloha.service.DripperService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.format.DateTimeFormatter;

/**
 * 滤杯服务实现。
 * <p>
 * 核心规则：
 * <ul>
 *   <li><b>数据隔离</b> — 所有查询/修改/删除均校验 {@code userId}，只能操作自己的滤杯</li>
 *   <li><b>逻辑删除</b> — MyBatis Plus {@code @TableLogic} 自动处理</li>
 *   <li><b>物理分页</b> — 列表查询走 {@link Page} + MySQL LIMIT，禁止内存分页</li>
 *   <li><b>归档</b> — 归档后不可编辑/删除，list 不可见，需先还原</li>
 *   <li><b>无缓存</b> — 查询直连 DB，不依赖 Redis</li>
 * </ul>
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class DripperServiceImpl implements DripperService {

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final DripperMapper dripperMapper;

    // ==================== 查询 ====================

    @Override
    public IPage<DripperVO> page(Long userId, DripperPageQuery query) {
        Page<Dripper> page = new Page<>(query.getPage(), query.getSize());
        Page<Dripper> result = dripperMapper.selectPageWithFilter(page, userId, query);
        return result.convert(this::toVO);
    }

    @Override
    public IPage<DripperVO> archivedPage(Long userId, DripperPageQuery query) {
        Page<Dripper> page = new Page<>(query.getPage(), query.getSize());
        Page<Dripper> result = dripperMapper.selectArchivedPage(page, userId, query);
        return result.convert(this::toVO);
    }

    @Override
    public DripperVO findById(Long userId, Long id) {
        Dripper dripper = getOwnedDripper(userId, id);
        return toVO(dripper);
    }

    // ==================== 写操作 ====================

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DripperVO create(Long userId, DripperCreateRequest request) {
        Dripper dripper = new Dripper();
        dripper.setUserId(userId);
        fillBean(dripper, request);
        dripperMapper.insert(dripper);
        return toVO(dripper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DripperVO update(Long userId, Long id, DripperUpdateRequest request) {
        Dripper dripper = getOwnedDripper(userId, id);
        checkNotArchived(dripper);
        fillBean(dripper, request);
        dripperMapper.updateById(dripper);
        return toVO(dripper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long userId, Long id) {
        Dripper dripper = getOwnedDripper(userId, id);
        checkNotArchived(dripper);
        dripperMapper.deleteById(id);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void archive(Long userId, Long id) {
        Dripper dripper = getOwnedDripper(userId, id);
        dripper.setArchived(1);
        dripperMapper.updateById(dripper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void restore(Long userId, Long id) {
        Dripper dripper = getOwnedDripper(userId, id);
        dripper.setArchived(0);
        dripperMapper.updateById(dripper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateSort(Long userId, Long id, DripperSortRequest request) {
        Dripper dripper = getOwnedDripper(userId, id);
        checkNotArchived(dripper);
        dripper.setSortOrder(request.getTargetPosition());
        dripperMapper.updateById(dripper);
    }

    // ==================== 复用方法 ====================

    /**
     * 获取属于当前用户的滤杯。
     */
    private Dripper getOwnedDripper(Long userId, Long id) {
        Dripper dripper = dripperMapper.selectById(id);
        if (dripper == null || !dripper.getUserId().equals(userId)) {
            throw new BusinessException("滤杯不存在");
        }
        return dripper;
    }

    /**
     * 校验滤杯未归档，已归档则抛异常。
     */
    private void checkNotArchived(Dripper dripper) {
        if (dripper.getArchived() != null && dripper.getArchived() == 1) {
            throw new BusinessException("已归档的滤杯不允许此操作，请先还原");
        }
    }

    /**
     * 将 DTO 字段写入 Entity（创建和更新共用）。
     */
    private void fillBean(Dripper dripper, DripperCreateRequest req) {
        dripper.setName(req.getName());
        dripper.setMaterial(req.getMaterial());
        dripper.setType(req.getType());
        dripper.setBrand(req.getBrand());
        dripper.setPrice(req.getPrice());
        dripper.setPurchaseDate(req.getPurchaseDate());
        dripper.setSortOrder(req.getSortOrder());
        dripper.setRemark(req.getRemark());
    }

    /**
     * Entity → VO 转换。
     */
    private DripperVO toVO(Dripper dripper) {
        return DripperVO.builder()
                .id(dripper.getId())
                .name(dripper.getName())
                .material(dripper.getMaterial())
                .type(dripper.getType())
                .brand(dripper.getBrand())
                .price(dripper.getPrice())
                .purchaseDate(dripper.getPurchaseDate())
                .sortOrder(dripper.getSortOrder())
                .remark(dripper.getRemark())
                .createTime(dripper.getCreateTime() != null ? dripper.getCreateTime().format(DATE_FMT) : null)
                .updateTime(dripper.getUpdateTime() != null ? dripper.getUpdateTime().format(DATE_FMT) : null)
                .build();
    }
}
