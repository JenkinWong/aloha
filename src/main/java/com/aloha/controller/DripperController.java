package com.aloha.controller;

import com.aloha.common.Result;
import com.aloha.model.dto.DripperCreateRequest;
import com.aloha.model.dto.DripperPageQuery;
import com.aloha.model.dto.DripperSortRequest;
import com.aloha.model.dto.DripperUpdateRequest;
import com.aloha.model.vo.DripperVO;
import com.aloha.security.SecurityUtils;
import com.aloha.service.DripperService;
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
 * 滤杯接口 — 滤杯 CRUD + 分页筛选 + 归档/还原 + 排序。
 * <p>
 * 所有操作均需登录，通过 {@code SecurityUtils.getCurrentUserId()} 获取当前用户，
 * Service 层校验数据所有权，做到用户间数据隔离。
 */
@RestController
@RequestMapping("/api/v1/drippers")
@RequiredArgsConstructor
public class DripperController {

    private final DripperService dripperService;

    /**
     * 分页查询我的滤杯（仅未归档）。
     * <p>
     * 支持按关键词（名称/品牌模糊匹配）、材质、类型、品牌精确筛选。
     *
     * @param query 分页 + 筛选条件
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    @GetMapping
    public Result<IPage<DripperVO>> list(@Valid DripperPageQuery query) {
        return Result.success(dripperService.page(SecurityUtils.getCurrentUserId(), query));
    }

    /**
     * 分页查询已归档的滤杯。
     *
     * @param query 分页 + 筛选条件
     * @return 分页结果，按 sort_order ASC, create_time DESC 排序
     */
    @GetMapping("/archived")
    public Result<IPage<DripperVO>> archivedList(@Valid DripperPageQuery query) {
        return Result.success(dripperService.archivedPage(SecurityUtils.getCurrentUserId(), query));
    }

    /**
     * 查看滤杯详情。
     *
     * @param id 滤杯 ID
     * @return 滤杯信息
     */
    @GetMapping("/{id}")
    public Result<DripperVO> detail(@PathVariable Long id) {
        return Result.success(dripperService.findById(SecurityUtils.getCurrentUserId(), id));
    }

    /**
     * 新增滤杯。
     *
     * @param request 名称、排序序号为必填，其余可选
     * @return 创建后的滤杯信息
     */
    @PostMapping
    public Result<DripperVO> create(@Valid @RequestBody DripperCreateRequest request) {
        return Result.success(dripperService.create(SecurityUtils.getCurrentUserId(), request));
    }

    /**
     * 编辑滤杯。
     * <p>
     * 仅允许修改自己的滤杯，全字段更新。已归档的滤杯不允许编辑。
     *
     * @param id      滤杯 ID
     * @param request 修改后的完整信息
     * @return 更新后的滤杯信息
     */
    @PutMapping("/{id}")
    public Result<DripperVO> update(@PathVariable Long id,
                                    @Valid @RequestBody DripperUpdateRequest request) {
        return Result.success(dripperService.update(SecurityUtils.getCurrentUserId(), id, request));
    }

    /**
     * 删除滤杯（逻辑删除）。
     * <p>
     * 已归档的滤杯不允许删除，需先还原。
     *
     * @param id 滤杯 ID
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        dripperService.delete(SecurityUtils.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 归档滤杯。
     * <p>
     * 归档后该滤杯将从 list 中隐藏，且不允许编辑、删除。
     *
     * @param id 滤杯 ID
     */
    @PostMapping("/{id}/archive")
    public Result<Void> archive(@PathVariable Long id) {
        dripperService.archive(SecurityUtils.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 从归档中还原滤杯。
     * <p>
     * 还原后恢复正常，可重新在 list 中展示及编辑。
     *
     * @param id 滤杯 ID
     */
    @PostMapping("/{id}/restore")
    public Result<Void> restore(@PathVariable Long id) {
        dripperService.restore(SecurityUtils.getCurrentUserId(), id);
        return Result.success();
    }

    /**
     * 调整滤杯排序位置。
     *
     * @param id      滤杯 ID
     * @param request 目标排序位置（从 0 开始）
     */
    @PutMapping("/{id}/sort")
    public Result<Void> updateSort(@PathVariable Long id,
                                   @Valid @RequestBody DripperSortRequest request) {
        dripperService.updateSort(SecurityUtils.getCurrentUserId(), id, request);
        return Result.success();
    }
}
