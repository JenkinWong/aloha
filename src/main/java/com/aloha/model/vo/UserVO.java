package com.aloha.model.vo;

import lombok.Builder;
import lombok.Data;

@Data
@Builder
public class UserVO {

    private Long id;
    private String email;
    private String createTime;
}
