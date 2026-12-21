package com.campus.lab.form;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * AI 实验室推荐入参。
 * 日期必填；开始/结束时间要么都填，要么都不填；偏好为自然语言关键词。
 */
@Data
public class AiRecommendForm {

    @NotNull(message = "请选择预约日期")
    @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
    private LocalDate date;

    @NotNull(message = "请填写参与人数")
    @Min(value = 1, message = "参与人数至少为 1")
    @Max(value = 500, message = "参与人数不能超过 500")
    private Integer participantCount = 1;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime startTime;

    @DateTimeFormat(pattern = "HH:mm")
    private LocalTime endTime;

    @Size(max = 200, message = "偏好描述最多 200 字")
    private String preference;
}
