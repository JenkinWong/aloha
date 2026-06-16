CREATE TABLE IF NOT EXISTS users (
    id          BIGINT       NOT NULL PRIMARY KEY COMMENT '雪花主键',
    email       VARCHAR(128) NOT NULL COMMENT '邮箱',
    password    VARCHAR(256) NOT NULL COMMENT '加密密码',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '状态: 1=正常, 0=禁用',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    update_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除: 0=未删除, 1=已删除',
    UNIQUE KEY uk_email (email)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户表';
