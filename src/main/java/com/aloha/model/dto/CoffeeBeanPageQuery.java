package com.aloha.model.dto;

import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 咖啡豆分页查询入参。
 * <p>
 * 除分页参数外，所有筛选条件均为可选，传值即精确匹配（keyword 为模糊匹配）。
 */
@Data
public class CoffeeBeanPageQuery {

    /** 页码，从 1 开始 */
    @Min(value = 1, message = "页码从1开始")
    private Integer page = 1;

    /** 每页条数 */
    @Min(value = 1, message = "每页至少1条")
    private Integer size = 10;

    /** 关键词（模糊匹配名称/烘豆商/庄园） */
    private String keyword;

    /** 产地精确匹配 */
    private String origin;

    /** 处理法精确匹配 */
    private String process;

    /** 烘焙度精确匹配 */
    private String roastLevel;

    /** 单品/拼配筛选 */
    private Integer isSingleOrigin;
}
