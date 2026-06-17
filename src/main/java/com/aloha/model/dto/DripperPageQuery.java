package com.aloha.model.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 滤杯分页查询入参。
 * <p>
 * 除分页参数外，所有筛选条件均为可选，传值即精确匹配（keyword 为模糊匹配）。
 */
@Data
public class DripperPageQuery {

    /** 页码，从 1 开始 */
    @Min(value = 1, message = "页码从1开始")
    private Integer page = 1;

    /** 每页条数 */
    @Min(value = 1, message = "每页至少1条")
    private Integer size = 10;

    /** 关键词（模糊匹配名称/品牌） */
    private String keyword;

    /** 材质精确匹配 */
    private String material;

    /** 滤杯类型精确匹配 */
    private String type;

    /** 品牌精确匹配 */
    private String brand;
}
