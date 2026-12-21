package com.campus.lab.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 预约详情：预约本体 + 实验室摘要 + 审核流水 + 当前用户可执行操作
 */
@Data
public class ReservationDetailVO {

    private ReservationVO reservation;

    private LabVO lab;

    private List<AuditRecordVO> audits = new ArrayList<>();

    private boolean canCancel;
}
