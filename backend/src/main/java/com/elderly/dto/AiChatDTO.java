package com.elderly.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * AI 问答请求
 */
@Data
public class AiChatDTO {

    @NotBlank(message = "问题不能为空")
    private String question;
}
