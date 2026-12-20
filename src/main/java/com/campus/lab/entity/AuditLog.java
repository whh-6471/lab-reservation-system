package com.campus.lab.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 管理操作审计日志（audit_logs）。
 * 审核、用户禁用/启用、角色修改、规则配置修改等管理动作同步写入。
 */
@Data
@Entity
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "operator_id")
    private Long operatorId;

    @Column(name = "operator_username", length = 50)
    private String operatorUsername;

    @Column(name = "operator_role", length = 20)
    private String operatorRole;

    @Column(name = "action", nullable = false, length = 50)
    private String action;

    @Column(name = "target_type", nullable = false, length = 50)
    private String targetType;

    @Column(name = "target_id")
    private Long targetId;

    @Column(name = "detail", length = 500)
    private String detail;

    @Column(name = "request_id", length = 64)
    private String requestId;

    @Column(name = "create_time", insertable = false, updatable = false)
    private LocalDateTime createTime;
}
