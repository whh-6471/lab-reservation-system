package com.campus.lab.vo;

import com.campus.lab.entity.Reservation;
import com.campus.lab.util.Formats;
import lombok.Data;

import java.time.format.DateTimeFormatter;

/**
 * 预约列表 / 详情出参，不含实体上的页面辅助方法
 */
@Data
public class ReservationVO {

    private static final DateTimeFormatter DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private Long id;
    private Long labId;
    private String labName;
    private String labLocation;
    private Long applicantId;
    private String applicantName;
    private String applicantRole;
    private String applicantRoleText;
    private String reservationDate;
    private String startTime;
    private String endTime;
    private String title;
    private String purpose;
    private Integer participantCount;
    private String remark;
    private String status;
    private String statusText;
    private String auditUserName;
    private String auditTime;
    private String rejectReason;
    private String cancelReason;
    private String createTime;

    public static ReservationVO from(Reservation r) {
        ReservationVO vo = new ReservationVO();
        vo.setId(r.getId());
        vo.setLabId(r.getLabId());
        vo.setLabName(r.getLabName());
        vo.setLabLocation(r.getLabLocation());
        vo.setApplicantId(r.getApplicantId());
        vo.setApplicantName(r.getApplicantName());
        vo.setApplicantRole(r.getApplicantRole());
        vo.setApplicantRoleText(r.getApplicantRoleText());
        vo.setReservationDate(r.getReservationDate() == null ? null
                : r.getReservationDate().format(Formats.DATE));
        vo.setStartTime(r.getStartTime() == null ? null : r.getStartTime().format(Formats.TIME));
        vo.setEndTime(r.getEndTime() == null ? null : r.getEndTime().format(Formats.TIME));
        vo.setTitle(r.getTitle());
        vo.setPurpose(r.getPurpose());
        vo.setParticipantCount(r.getParticipantCount());
        vo.setRemark(r.getRemark());
        vo.setStatus(r.getStatus());
        vo.setStatusText(r.getStatusText());
        vo.setAuditUserName(r.getAuditUserName());
        vo.setAuditTime(r.getAuditTime() == null ? null : r.getAuditTime().format(DATETIME));
        vo.setRejectReason(r.getRejectReason());
        vo.setCancelReason(r.getCancelReason());
        vo.setCreateTime(r.getCreateTime() == null ? null : r.getCreateTime().format(DATETIME));
        return vo;
    }
}
