package com.aloha.service;

import com.aloha.common.BusinessException;
import com.aloha.model.dto.DripperCreateRequest;
import com.aloha.model.dto.DripperPageQuery;
import com.aloha.model.dto.DripperSortRequest;
import com.aloha.model.dto.DripperUpdateRequest;
import com.aloha.model.vo.DripperVO;
import com.baomidou.mybatisplus.core.metadata.IPage;

/**
 * 滤杯服务接口。
 * <p>
 * 所有方法均需要传入 {@code userId}，由 Service 层校验数据所有权，确保用户间数据隔离。
 * 本模块不使用 Redis 缓存，查询直连 DB。
 */
public interface DripperService {

    /**
     * 分页查询我的滤杯（仅未归档）。
     *
     * @param userId 当前用户 ID
     * @param query  分页 + 筛选条件（关键词、材质、类型、品牌）
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    IPage<DripperVO> page(Long userId, DripperPageQuery query);

    /**
     * 分页查询已归档的滤杯。
     *
     * @param userId 当前用户 ID
     * @param query  分页 + 筛选条件
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    IPage<DripperVO> archivedPage(Long userId, DripperPageQuery query);

    /**
     * 查看滤杯详情。
     *
     * @param userId 当前用户 ID
     * @param id     滤杯 ID
     * @return 滤杯信息
     * @throws BusinessException 滤杯不存在或不属于当前用户
     */
    DripperVO findById(Long userId, Long id);

    /**
     * 新增滤杯。
     *
     * @param userId  当前用户 ID
     * @param request 名称、排序序号为必填，其余可选
     * @return 创建后的滤杯信息
     */
    DripperVO create(Long userId, DripperCreateRequest request);

    /**
     * 编辑滤杯（全字段更新）。
     * <p>
     * 已归档的滤杯不允许编辑。
     *
     * @param userId  当前用户 ID
     * @param id      滤杯 ID
     * @param request 修改后的完整信息
     * @return 更新后的滤杯信息
     * @throws BusinessException 滤杯不存在、不属于当前用户、或已归档
     */
    DripperVO update(Long userId, Long id, DripperUpdateRequest request);

    /**
     * 删除滤杯（逻辑删除）。
     * <p>
     * 已归档的滤杯不允许删除，需先还原后再删除。
     *
     * @param userId 当前用户 ID
     * @param id     滤杯 ID
     * @throws BusinessException 滤杯不存在、不属于当前用户、或已归档
     */
    void delete(Long userId, Long id);

    /**
     * 归档滤杯。
     * <p>
     * 归档后该滤杯将从 list 中隐藏，且不允许编辑、删除。
     *
     * @param userId 当前用户 ID
     * @param id     滤杯 ID
     * @throws BusinessException 滤杯不存在或不属于当前用户
     */
    void archive(Long userId, Long id);

    /**
     * 从归档中还原滤杯。
     * <p>
     * 还原后恢复正常，可重新在 list 中展示及编辑。
     *
     * @param userId 当前用户 ID
     * @param id     滤杯 ID
     * @throws BusinessException 滤杯不存在或不属于当前用户
     */
    void restore(Long userId, Long id);

    /**
     * 调整滤杯排序位置。
     *
     * @param userId  当前用户 ID
     * @param id      滤杯 ID
     * @param request 目标排序位置
     * @throws BusinessException 滤杯不存在或不属于当前用户
     */
    void updateSort(Long userId, Long id, DripperSortRequest request);
}
