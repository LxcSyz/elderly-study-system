package com.elderly.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * AI 陪伴聊天请求：当前消息 + 多轮历史
 */
@Data
public class CompanionChatDTO {

    /** 老人刚说的一句话 */
    @NotBlank(message = "消息不能为空")
    private String message;

    /** 历史消息，role 取 user/ai，content 为纯文本 */
    private List<Map<String, String>> history;
}
