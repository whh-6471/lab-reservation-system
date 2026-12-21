package com.campus.lab.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

import java.util.List;

/**
 * AI 问答响应。
 */
@Data
@AllArgsConstructor
public class AiChatVO {

    private String answer;

    private List<String> sources;

    /** true 表示本次没有调用大模型，使用系统规则回答 */
    private boolean fallback;

    private String model;
}
