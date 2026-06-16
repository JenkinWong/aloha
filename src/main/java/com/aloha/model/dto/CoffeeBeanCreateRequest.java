package com.aloha.model.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 新增/克隆咖啡豆的入参。
 */
@Data
public class CoffeeBeanCreateRequest {

    /** 名称（必填） */
    @NotBlank(message = "名称不能为空")
    private String name;

    /** 净含量克数（必填） */
    @NotNull(message = "净含量不能为空")
    private Integer netWeight;

    /** 价格元（必填，>0） */
    @NotNull(message = "价格不能为空")
    @DecimalMin(value = "0.01", message = "价格必须大于0")
    private BigDecimal price;

    /** 烘豆商 */
    private String roaster;

    /** 庄园 */
    private String estate;

    /** 处理站 */
    private String station;

    /** 烘焙日期 */
    private LocalDate roastDate;

    /** 赏味期 */
    private LocalDate bestBefore;

    /** 1=单品豆, 0=拼配豆（必填） */
    @NotNull(message = "请选择单品豆或拼配豆")
    private Integer isSingleOrigin;

    /** 产地 */
    private String origin;

    /** 处理法 */
    private String process;

    /** 豆种 */
    private String variety;

    /** 烘焙度 */
    private String roastLevel;

    /** 风味描述 */
    private String flavorNotes;

    /** 备注 */
    private String remark;
}
