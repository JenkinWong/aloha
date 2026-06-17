package com.aloha.model.dto;

import lombok.Data;
import lombok.EqualsAndHashCode;

/**
 * 编辑滤杯的入参，字段与新增相同。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class DripperUpdateRequest extends DripperCreateRequest {
}
