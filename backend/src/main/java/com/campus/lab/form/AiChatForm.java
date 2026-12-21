package com.campus.lab.form;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * AI 助手问答入参。
 */
@Data
public class AiChatForm {

    @NotBlank(message = "请输入问题")
    @Size(max = 500, message = "问题最多 500 字")
    private String message;
}
