package com.campus.lab.vo;

import com.campus.lab.entity.AuditRecord;
import lombok.Data;

import java.time.format.DateTimeFormatter;

/**
 * 审核流水出参
 */
@Data
public class AuditRecordVO {

    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Long id;
    private String auditorName;
    private String action;
    private String actionText;
    private String reason;
    private String createTime;

    public static AuditRecordVO from(AuditRecord record) {
        AuditRecordVO vo = new AuditRecordVO();
        vo.setId(record.getId());
        vo.setAuditorName(record.getAuditorName());
        vo.setAction(record.getAction());
        vo.setActionText(record.getActionText());
        vo.setReason(record.getReason());
        vo.setCreateTime(record.getCreateTime() == null ? null : record.getCreateTime().format(DATETIME));
        return vo;
    }
}
