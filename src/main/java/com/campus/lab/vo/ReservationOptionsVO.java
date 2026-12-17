package com.campus.lab.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 预约提交页所需的全部选项，一次请求返回
 */
@Data
public class ReservationOptionsVO {

    private List<LabVO> labs = new ArrayList<>();

    private Rules rules;

    private DateRange dateRange;

    @Data
    public static class Rules {
        private Integer maxDurationHours;
        private Integer advanceDays;
        private String bookingRules;
    }

    @Data
    public static class DateRange {
        private String minDate;
        private String maxDate;
    }
}
