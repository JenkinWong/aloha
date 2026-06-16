package com.aloha.controller;

import com.aloha.common.Result;
import com.aloha.model.dto.CoffeeBeanCreateRequest;
import com.aloha.model.dto.CoffeeBeanPageQuery;
import com.aloha.model.dto.CoffeeBeanUpdateRequest;
import com.aloha.model.vo.CoffeeBeanVO;
import com.aloha.security.SecurityUtils;
import com.aloha.service.CoffeeBeanService;
import com.baomidou.mybatisplus.core.metadata.IPage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 咖啡豆接口 — 豆仓 CRUD + 分页筛选 + 克隆 + 归档/还原。
 * <p>
 * 所有操作均需登录，通过 {@code SecurityUtils.getCurrentUserId()} 获取当前用户，
 * Service 层校验数据所有权，做到用户间数据隔离。
 */
@RestController
@RequestMapping("/api/v1/coffee-beans")
@RequiredArgsConstructor
public class CoffeeBeanController {

    private final CoffeeBeanService coffeeBeanService;

    /**
     * 分页查询我的咖啡豆（仅未归档）。
     * <p>
     * 支持按关键词（名称/烘豆商/庄园模糊匹配）、产地、处理法、烘焙度、单品/拼配筛选。
     *
     * @param query 分页 + 筛选条件
     * @return 分页结果，按创建时间倒序
     */
    @GetMapping
    public Result<IPage<CoffeeBeanVO>> list(@Valid CoffeeBeanPageQuery query) {
        return Result.success(coffeeBeanService.page(SecurityUtils.getCurrentUserId(), query));
    }

    /**
     * 分页查询已归档的咖啡豆。
     *
     * @param query 分页 + 筛选条件
     * @return 分页结果，按创建时间倒序
     */
    @GetMapping("/archived")
    public Result<IPage<CoffeeBeanVO>> archivedList(@Valid CoffeeBeanPageQuery query) {
        return Result.success(coffeeBeanService.archivedPage(SecurityUtils.getCurrentUserId(), query));
    }

    /**
     * 查看咖啡豆详情。
     *
     * @param id 咖啡豆 ID
     * @return 咖啡豆信息
     */
    @GetMapping("/{id}")
    public Result<CoffeeBeanVO> detail(@PathVariable Long id) {
        return Result.success(coffeeBeanService.findById(SecurityUtils.getCurrentUserId(), id));
    }

    /**
     * 新增咖啡豆。
     *
     * @param request 名称、净含量、价格为必填，其余可选
     * @return 创建后的咖啡豆信息
     */
    @PostMapping
    public Result<CoffeeBeanVO> create(@Valid @RequestBody CoffeeBeanCreateRequest request) {
        return Result.success(coffeeBeanService.create(SecurityUtils.getCurrentUserId(), request));
    }

    /**
     * 编辑咖啡豆。
     * <p>
     * 仅允许修改自己的豆子，全字段更新。已归档的豆子不允许编辑。
     *
     * @param id      咖啡豆 ID
     * @param request 修改后的完整信息
     * @return 更新后的咖啡豆信息
     */
    @PutMapping("/{id}")
    public Result<CoffeeBeanVO> update(@PathVariable Long id,
                                       @Valid @RequestBody CoffeeBeanUpdateRequest request) {
        return Result.success(coffeeBeanService.update(SecurityUtils.getCurrentUserId(), id, request));
    }

    /**
     * 删除咖啡豆（逻辑删除）。
     * <p>
     * 已归档的咖啡豆不允许删除，需先还原。
     *
     * @param id 咖啡豆 ID
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        coffeeBeanService.delete(SecurityUtils.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 克隆咖啡豆。
     * <p>
     * 复制指定咖啡豆的全部业务信息（名称、产地、处理法等），
     * 生成一条新的记录，避免重复购买相同豆子时手动填写。
     * 已归档的豆子不允许克隆。
     *
     * @param id 源咖啡豆 ID
     * @return 新创建的咖啡豆
     */
    @PostMapping("/{id}/clone")
    public Result<CoffeeBeanVO> clone(@PathVariable Long id) {
        return Result.success(coffeeBeanService.clone(SecurityUtils.getCurrentUserId(), id));
    }

    /**
     * 归档咖啡豆。
     * <p>
     * 归档后该豆子将从 list 中隐藏，且不允许编辑、删除、克隆。
     *
     * @param id 咖啡豆 ID
     */
    @PostMapping("/{id}/archive")
    public Result<Void> archive(@PathVariable Long id) {
        coffeeBeanService.archive(SecurityUtils.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 从归档中还原咖啡豆。
     * <p>
     * 还原后恢复正常，可重新在 list 中展示及编辑。
     *
     * @param id 咖啡豆 ID
     */
    @PostMapping("/{id}/restore")
    public Result<Void> restore(@PathVariable Long id) {
        coffeeBeanService.restore(SecurityUtils.getCurrentUserId(), id);
        return Result.success();
    }
}
