package com.aloha.service;

import com.aloha.model.dto.CoffeeBeanCreateRequest;
import com.aloha.model.dto.CoffeeBeanPageQuery;
import com.aloha.model.dto.CoffeeBeanUpdateRequest;
import com.aloha.model.vo.CoffeeBeanVO;
import com.baomidou.mybatisplus.core.metadata.IPage;

/**
 * 咖啡豆服务接口。
 * <p>
 * 所有方法均需要传入 {@code userId}，由 Service 层校验数据所有权，确保用户间数据隔离。
 */
public interface CoffeeBeanService {

    /**
     * 分页查询我的咖啡豆（仅未归档）。
     *
     * @param userId 当前用户 ID
     * @param query  分页 + 筛选条件（关键词、产地、处理法、烘焙度、单品/拼配）
     * @return 分页结果，按创建时间倒序
     */
    IPage<CoffeeBeanVO> page(Long userId, CoffeeBeanPageQuery query);

    /**
     * 查看咖啡豆详情。
     *
     * @param userId 当前用户 ID
     * @param id     咖啡豆 ID
     * @return 咖啡豆信息
     * @throws com.aloha.common.BusinessException 咖啡豆不存在或不属于当前用户
     */
    CoffeeBeanVO findById(Long userId, Long id);

    /**
     * 新增咖啡豆。
     *
     * @param userId  当前用户 ID
     * @param request 名称、净含量、价格为必填，其余可选
     * @return 创建后的咖啡豆信息
     */
    CoffeeBeanVO create(Long userId, CoffeeBeanCreateRequest request);

    /**
     * 编辑咖啡豆（全字段更新）。
     * <p>
     * 已归档的咖啡豆不允许编辑。
     *
     * @param userId  当前用户 ID
     * @param id      咖啡豆 ID
     * @param request 修改后的完整信息
     * @return 更新后的咖啡豆信息
     * @throws com.aloha.common.BusinessException 咖啡豆不存在、不属于当前用户、或已归档
     */
    CoffeeBeanVO update(Long userId, Long id, CoffeeBeanUpdateRequest request);

    /**
     * 删除咖啡豆（逻辑删除）。
     * <p>
     * 已归档的咖啡豆不允许删除，需先还原后再删除。
     *
     * @param userId 当前用户 ID
     * @param id     咖啡豆 ID
     * @throws com.aloha.common.BusinessException 咖啡豆不存在、不属于当前用户、或已归档
     */
    void delete(Long userId, Long id);

    /**
     * 克隆咖啡豆。
     * <p>
     * 复制源豆子的所有业务字段（名称、产地、处理法等），系统字段（id、createTime 等）由数据库自动生成。
     * 已归档的咖啡豆不允许克隆。
     *
     * @param userId 当前登录用户 ID
     * @param id     源咖啡豆 ID
     * @return 新创建的咖啡豆
     * @throws com.aloha.common.BusinessException 源咖啡豆不存在、不属于当前用户、或已归档
     */
    CoffeeBeanVO clone(Long userId, Long id);

    /**
     * 归档咖啡豆。
     * <p>
     * 归档后该豆子将从 list 中隐藏，且不允许编辑、删除、克隆。
     *
     * @param userId 当前用户 ID
     * @param id     咖啡豆 ID
     * @throws com.aloha.common.BusinessException 咖啡豆不存在或不属于当前用户
     */
    void archive(Long userId, Long id);

    /**
     * 从归档中还原咖啡豆。
     * <p>
     * 还原后该豆子恢复正常，可在 list 中展示及编辑。
     *
     * @param userId 当前用户 ID
     * @param id     咖啡豆 ID
     * @throws com.aloha.common.BusinessException 咖啡豆不存在或不属于当前用户
     */
    void restore(Long userId, Long id);

    /**
     * 分页查询已归档的咖啡豆。
     *
     * @param userId 当前用户 ID
     * @param query  分页 + 筛选条件
     * @return 分页结果，按创建时间倒序
     */
    IPage<CoffeeBeanVO> archivedPage(Long userId, CoffeeBeanPageQuery query);
}
