package com.campus.lab.vo;

import lombok.AllArgsConstructor;
import lombok.Data;

/**
 * AI 状态响应，不返回任何密钥信息。
 */
@Data
@AllArgsConstructor
public class AiStatusVO {

    private boolean enabled;

    private String model;

    private String mode;
}
