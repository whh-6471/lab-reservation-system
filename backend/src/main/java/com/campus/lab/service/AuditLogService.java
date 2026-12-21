package com.campus.lab.service;

import com.campus.lab.common.LoginUser;
import com.campus.lab.entity.AuditLog;
import com.campus.lab.repository.AuditLogRepository;
import com.campus.lab.security.RequestIdFilter;
import lombok.RequiredArgsConstructor;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 管理操作审计日志写入。调用方事务内同步落库，失败时与业务操作一起回滚。
 */
@Service
@RequiredArgsConstructor
public class AuditLogService {

    public static final String TARGET_RESERVATION = "RESERVATION";
    public static final String TARGET_USER = "USER";
    public static final String TARGET_SYSTEM_CONFIG = "SYSTEM_CONFIG";

    public static final String ACTION_RESERVATION_AUDIT = "RESERVATION_AUDIT";
    public static final String ACTION_RESERVATION_AUTO_APPROVE = "RESERVATION_AUTO_APPROVE";
    public static final String ACTION_USER_DISABLE = "USER_DISABLE";
    public static final String ACTION_USER_ENABLE = "USER_ENABLE";
    public static final String ACTION_USER_ROLE_UPDATE = "USER_ROLE_UPDATE";
    public static final String ACTION_SYSTEM_CONFIG_UPDATE = "SYSTEM_CONFIG_UPDATE";

    private final AuditLogRepository auditLogRepository;

    @Transactional
    public void record(LoginUser operator, String action, String targetType, Long targetId, String detail) {
        AuditLog entry = new AuditLog();
        if (operator != null) {
            entry.setOperatorId(operator.getId());
            entry.setOperatorUsername(operator.getUsername());
            entry.setOperatorRole(operator.getRole());
        }
        entry.setAction(action);
        entry.setTargetType(targetType);
        entry.setTargetId(targetId);
        entry.setDetail(truncate(detail));
        entry.setRequestId(MDC.get(RequestIdFilter.MDC_KEY));
        auditLogRepository.save(entry);
    }

    private String truncate(String value) {
        if (value == null || value.length() <= 500) {
            return value;
        }
        return value.substring(0, 500);
    }
}
