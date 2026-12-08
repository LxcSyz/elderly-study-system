package com.elderly.util;

import com.elderly.common.BizException;
import com.elderly.config.DeepSeekConfig;
import com.elderly.service.impl.SysConfigService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestTemplate;

import java.net.InetAddress;
import java.net.URI;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DeepSeek 大模型问答工具：调用 chat/completions 接口
 * 调用失败抛出 BizException，由调用方降级到内置知识库
 */
@Slf4j
@Component
public class DeepSeekUtil {

    /** 适老化系统提示词 */
    private static final String SYSTEM_PROMPT =
            "你是老年数字素养学习平台的AI助手，服务对象是中老年朋友。回答要求：" +
            "1.用通俗易懂的大白话，避免专业术语；" +
            "2.尽量简短，300字以内，分点说明；" +
            "3.涉及政务办事、手机操作、反诈科普、便民生活时给出具体可操作的步骤；" +
            "4.涉及转账、中奖、验证码、投资理财等话题时提醒谨防诈骗。";

    private final RestTemplate restTemplate;
    private final DeepSeekConfig config;
    private final SysConfigService sysConfigService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public DeepSeekUtil(@Qualifier("deepseekRestTemplate") RestTemplate restTemplate,
                        DeepSeekConfig config,
                        SysConfigService sysConfigService) {
        this.restTemplate = restTemplate;
        this.config = config;
        this.sysConfigService = sysConfigService;
    }

    /** 生效的 API 地址：后台配置优先，空则回退 yml */
    private String effectiveApiUrl() {
        return sysConfigService.get("ai_api_url", config.getApiUrl());
    }

    /** 生效的模型名：后台配置优先，空则回退 yml */
    private String effectiveModel() {
        return sysConfigService.get("ai_model", config.getModel());
    }

    /** 生效的 API Key：后台配置优先，空则回退 yml/环境变量 */
    private String effectiveApiKey() {
        return sysConfigService.get("ai_api_key", config.getApiKey() == null ? "" : config.getApiKey());
    }

    /** 是否具备可用密钥（无密钥直接调用必然失败，调用方据此降级） */
    public boolean hasUsableKey() {
        String key = effectiveApiKey();
        return key != null && !key.isBlank();
    }

    /**
     * 向 DeepSeek 提问（固定系统提示词，单轮问答）
     *
     * @param question 用户问题
     * @return 大模型回答（已去除 Markdown 标记，适合 TTS 朗读）
     */
    public String ask(String question) {
        return chat(SYSTEM_PROMPT,
                List.of(Map.of("role", "user", "content", question)), 0.7, 500);
    }

    /**
     * 通用对话：支持自定义人设提示词与多轮历史，供 AI 陪伴等场景使用。
     *
     * @param systemPrompt 人设提示词，为空时不发送 system 消息
     * @param history      历史消息，role 取 user/assistant，content 为纯文本
     * @param temperature  随机度，温柔陪聊建议 0.8
     * @param maxTokens    最大输出 token
     * @return 大模型回答（已去除 Markdown 标记，适合 TTS 朗读）
     */
    public String chat(String systemPrompt, List<Map<String, String>> history,
                       double temperature, int maxTokens) {
        String apiUrl = effectiveApiUrl();
        validateApiUrl(apiUrl);
        String apiKey = effectiveApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            throw new BizException("未配置 AI 密钥");
        }
        Map<String, Object> body = new HashMap<>();
        body.put("model", effectiveModel());
        List<Map<String, String>> messages = new ArrayList<>();
        if (systemPrompt != null && !systemPrompt.isBlank()) {
            messages.add(Map.of("role", "system", "content", systemPrompt));
        }
        if (history != null) {
            messages.addAll(history);
        }
        body.put("messages", messages);
        body.put("temperature", temperature);
        body.put("max_tokens", maxTokens);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(apiKey);
        HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.exchange(
                    apiUrl, HttpMethod.POST, request, String.class);
            JsonNode node = objectMapper.readTree(response.getBody());
            JsonNode content = node.path("choices").path(0).path("message").path("content");
            if (content.isMissingNode() || content.asText().isEmpty()) {
                throw new BizException("DeepSeek 返回内容为空");
            }
            return cleanMarkdown(content.asText().trim());
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("DeepSeek 调用失败: {}", e.getMessage());
            throw new BizException("DeepSeek 服务暂不可用");
        }
    }

    /** 校验 AI 接口地址，阻断非 https 与内网/回环/元数据地址，防范 SSRF */
    static void validateApiUrl(String apiUrl) {
        if (apiUrl == null || apiUrl.isBlank()) {
            throw new BizException("AI 接口地址未配置");
        }
        URI uri;
        try {
            uri = URI.create(apiUrl.trim());
        } catch (IllegalArgumentException e) {
            throw new BizException("AI 接口地址格式非法");
        }
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new BizException("AI 接口地址必须使用 https 协议");
        }
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BizException("AI 接口地址缺少主机名");
        }
        String lowerHost = host.toLowerCase();
        if ("localhost".equals(lowerHost) || lowerHost.endsWith(".local") || lowerHost.endsWith(".internal")) {
            throw new BizException("AI 接口地址不允许指向本地或内网主机");
        }
        try {
            for (InetAddress addr : InetAddress.getAllByName(host)) {
                if (addr.isAnyLocalAddress() || addr.isLoopbackAddress()
                        || addr.isLinkLocalAddress() || addr.isSiteLocalAddress()
                        || addr.isMulticastAddress()) {
                    throw new BizException("AI 接口地址不允许指向内网或回环地址");
                }
            }
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            throw new BizException("AI 接口域名无法解析");
        }
    }

    /**
     * 清洗 Markdown 标记：去除 **、*、#、`、[]() 等，保留纯文本。
     * 避免 TTS 引擎将 ** 等符号当作文本朗读（"星号星号"）或导致合成异常。
     */
    static String cleanMarkdown(String text) {
        if (text == null || text.isEmpty()) {
            return text;
        }
        return text
                // 去标题井号（#、##、###）
                .replaceAll("^#{1,6}\\s*", "")
                .replaceAll("\\n#{1,6}\\s*", "\n")
                // 去粗体/斜体（**text**、*text*、__text__、_text_）
                .replaceAll("\\*\\*(.+?)\\*\\*", "$1")
                .replaceAll("(?<!\\*)\\*(?!\\*)", "")
                .replaceAll("__(.+?)__", "$1")
                .replaceAll("(?<!_)_(?!_)", "")
                // 去行内代码（`code`）
                .replaceAll("`([^`]+)`", "$1")
                // 去代码块围栏
                .replaceAll("```[a-zA-Z]*\\n?", "")
                .replaceAll("```", "")
                // 去链接 [text](url) -> text
                .replaceAll("\\[([^]]+)]\\([^)]+\\)", "$1")
                // 去图片 ![alt](url) -> alt
                .replaceAll("!\\[([^]]*)]\\([^)]+\\)", "$1")
                // 去引用前缀 >
                .replaceAll("(?m)^>\\s*", "")
                // 去列表标记（-、*、+、数字.）
                .replaceAll("(?m)^\\s*[-*+]\\s+", "")
                .replaceAll("(?m)^\\s*\\d+\\.\\s+", "")
                // 去水平线
                .replaceAll("(?m)^[-*_]{3,}\\s*$", "")
                // 去多余星号（兜底）
                .replaceAll("\\*+", "")
                .replaceAll("#{1,}", "")
                .trim();
    }
}
