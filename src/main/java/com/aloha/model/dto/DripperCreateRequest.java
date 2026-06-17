package com.aloha.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 新增滤杯的入参。
 */
@Data
public class DripperCreateRequest {

    /** 名称（必填） */
    @NotBlank(message = "名称不能为空")
    private String name;

    /** 材质（陶瓷/塑料/金属/玻璃/树脂等） */
    private String material;

    /** 滤杯类型（锥形 V60/平底/扇形/折纸等） */
    private String type;

    /** 品牌 */
    private String brand;

    /** 购入价格（元，若填则必须 >0） */
    @DecimalMin(value = "0.01", message = "价格必须大于0")
    private BigDecimal price;

    /** 购入日期 */
    private LocalDate purchaseDate;

    /** 排序序号 */
    @NotNull(message = "排序序号不能为空")
    private Integer sortOrder;

    /** 备注 */
    private String remark;
}
