package com.aloha.model.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 滤杯排序调整入参。
 */
@Data
public class DripperSortRequest {

    /** 目标排序位置（从 0 开始） */
    @NotNull(message = "目标位置不能为空")
    @Min(value = 0, message = "目标位置不能为负数")
    private Integer targetPosition;
}
