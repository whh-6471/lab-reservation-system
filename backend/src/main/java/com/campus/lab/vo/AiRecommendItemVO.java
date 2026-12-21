package com.campus.lab.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 单个实验室推荐结果。
 */
@Data
public class AiRecommendItemVO {

    private Long labId;

    private String code;

    private String name;

    private String location;

    private Integer capacity;

    private String openStart;

    private String openEnd;

    /** 0-100 的规则匹配分 */
    private int score;

    private List<String> reasons = new ArrayList<>();

    private List<Slot> availableSlots = new ArrayList<>();

    public record Slot(String start, String end) {
    }
}
