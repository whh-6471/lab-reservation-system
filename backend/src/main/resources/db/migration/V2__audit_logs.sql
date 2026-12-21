-- ============================================================
-- Flyway V2：管理操作审计日志表
-- 使用 IF NOT EXISTS，兼容已经通过旧 SQL 脚本创建过该表的数据库。
-- ============================================================
CREATE TABLE IF NOT EXISTS audit_logs (
    id                BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    operator_id       BIGINT       DEFAULT NULL COMMENT '操作人ID',
    operator_username VARCHAR(50)  DEFAULT NULL COMMENT '操作人账号快照',
    operator_role     VARCHAR(20)  DEFAULT NULL COMMENT '操作人角色快照',
    action            VARCHAR(50)  NOT NULL COMMENT '动作：RESERVATION_AUDIT / USER_DISABLE / USER_ENABLE / USER_ROLE_UPDATE / SYSTEM_CONFIG_UPDATE',
    target_type       VARCHAR(50)  NOT NULL COMMENT '目标类型：RESERVATION / USER / SYSTEM_CONFIG',
    target_id         BIGINT       DEFAULT NULL COMMENT '目标ID',
    detail            VARCHAR(500) DEFAULT NULL COMMENT '操作明细（不记录密码、Token等敏感信息）',
    request_id        VARCHAR(64)  DEFAULT NULL COMMENT '请求ID',
    create_time       DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '记录时间',
    PRIMARY KEY (id),
    KEY idx_audit_logs_operator (operator_id),
    KEY idx_audit_logs_target (target_type, target_id),
    KEY idx_audit_logs_create_time (create_time)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '管理操作审计日志表';
