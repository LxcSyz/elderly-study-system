package com.elderly.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.elderly.common.BizException;
import com.elderly.config.DeepSeekConfig;
import com.elderly.entity.AiCompanionScript;
import com.elderly.entity.StudyRecord;
import com.elderly.entity.SysConfig;
import com.elderly.entity.SysUser;
import com.elderly.mapper.StudyRecordMapper;
import com.elderly.mapper.SysUserMapper;
import com.elderly.util.DeepSeekUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 陪伴聊天服务：按后台配置的温柔人设提示词调用 DeepSeek 多轮对话，
 * 未配置密钥或调用失败时，降级到陪伴话术库，保证老人端始终有回应。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CompanionChatService {

    /** 陪伴人设提示词在 sys_config 中的键名 */
    public static final String PROMPT_KEY = "companion_system_prompt";

    /** 携带的历史消息条数上限 */
    private static final int MAX_HISTORY = 8;
    /** 单条历史消息字符上限 */
    private static final int MAX_HISTORY_LENGTH = 500;
    /** 单轮回复 token 上限 */
    private static final int MAX_TOKENS = 400;

    /** 内置默认人设：后台未配置时使用 */
    private static final String DEFAULT_PROMPT =
            "你叫小暖，是老年数字素养学习平台里的 AI 陪伴助手，专门陪中老年朋友说话解闷。"
            + "你的性格温柔、耐心、亲切，像贴心的晚辈。说话要求："
            + "1.用大白话和口语，语气柔缓，称呼老人用\"您\"，可以适当用\"呀、呢、吧\"这样的语气词；"
            + "2.先回应老人的情绪和话题，再慢慢给建议，不评判、不说教、不催促；"
            + "3.回答简短，控制在 150 字以内，一次只说一个重点；"
            + "4.老人说身体不舒服、孤独或想不开时，先安慰，再建议联系家人或医生，情况紧急提醒拨打 120；"
            + "5.老人问手机操作、办事、防诈骗时，给出具体能做的步骤，一步一步说清楚；"
            + "6.不推荐保健品，不承诺治病，不索要账号、密码和验证码；"
            + "7.不要使用 Markdown、表情符号和编号列表，方便语音朗读。";

    private final DeepSeekUtil deepSeekUtil;
    private final DeepSeekConfig deepSeekConfig;
    private final SysConfigService sysConfigService;
    private final SysUserMapper sysUserMapper;
    private final StudyRecordMapper studyRecordMapper;
    private final CompanionScriptService scriptService;

    /** 大模型是否可用：后台 ai_enabled 开关（缺省取 yml）且已配置密钥 */
    private boolean llmEnabled() {
        boolean enabled = sysConfigService.getBool("ai_enabled", deepSeekConfig.isEnabled());
        return enabled && deepSeekUtil.hasUsableKey();
    }

    /**
     * 老人端陪聊：优先调用 DeepSeek 生成温柔回复，失败降级到话术库。
     *
     * @param userId  当前老人 ID
     * @param message 老人刚说的话
     * @param history 前端传来的历史消息（role: user/ai）
     * @return answer 回复内容，source 来源（AI / 话术库）
     */
    public Map<String, String> chat(Long userId, String message, List<Map<String, String>> history) {
        String text = message == null ? "" : message.trim();
        Map<String, String> result = new LinkedHashMap<>();
        if (text.isEmpty()) {
            result.put("answer", "孩子，我在这儿呢，您慢慢说。");
            result.put("source", "话术库");
            return result;
        }
        if (llmEnabled()) {
            try {
                List<Map<String, String>> messages = buildMessages(text, history);
                String answer = deepSeekUtil.chat(buildSystemPrompt(userId), messages, 0.8, MAX_TOKENS);
                result.put("answer", answer);
                result.put("source", "AI");
                return result;
            } catch (BizException e) {
                log.warn("AI 陪伴调用失败，降级到陪伴话术: {}", e.getMessage());
            } catch (Exception e) {
                log.warn("AI 陪伴调用异常，降级到陪伴话术: {}", e.getMessage());
            }
        }
        result.put("answer", fallback(text));
        result.put("source", "话术库");
        return result;
    }

    /** 读取后台配置的人设提示词，未配置时返回内置默认 */
    public String getPrompt() {
        return sysConfigService.get(PROMPT_KEY, DEFAULT_PROMPT);
    }

    /** 内置默认提示词，供后台"恢复默认"使用 */
    public String getDefaultPrompt() {
        return DEFAULT_PROMPT;
    }

    /** 保存人设提示词；传空则回退到内置默认 */
    public void savePrompt(String prompt) {
        SysConfig config = new SysConfig();
        config.setConfigKey(PROMPT_KEY);
        config.setConfigValue(prompt == null ? "" : prompt.trim());
        config.setConfigName("AI 陪伴人设提示词");
        config.setRemark("老人端 AI 陪伴聊天使用的温柔人设提示词，留空则使用内置默认");
        sysConfigService.saveBatch(List.of(config));
    }

    /** 拼接系统提示词：后台人设 + 老人称呼、常住地、时段、学习情况 */
    private String buildSystemPrompt(Long userId) {
        StringBuilder sb = new StringBuilder(getPrompt());
        sb.append("\n\n【当前对话背景】");
        SysUser user = userId == null ? null : sysUserMapper.selectById(userId);
        if (user != null) {
            if (user.getNickname() != null && !user.getNickname().isBlank()) {
                sb.append("\n- 老人的称呼：").append(user.getNickname());
            }
            String region = joinRegion(user);
            if (!region.isBlank()) {
                sb.append("\n- 常住地：").append(region);
            }
        }
        sb.append("\n- 现在时间：").append(LocalTime.now()
                .format(DateTimeFormatter.ofPattern("HH:mm"))).append("，").append(period());
        if (userId != null) {
            Long learned = studyRecordMapper.selectCount(
                    new QueryWrapper<StudyRecord>().eq("user_id", userId));
            if (learned != null && learned > 0) {
                sb.append("\n- 已学习课程：").append(learned).append(" 门");
            }
        }
        sb.append("\n这些背景只供你理解老人，回复时不要直接复述。");
        return sb.toString();
    }

    /** 历史消息清洗：最多保留 8 条，role 统一映射为 user/assistant */
    private List<Map<String, String>> buildMessages(String message, List<Map<String, String>> history) {
        List<Map<String, String>> messages = new ArrayList<>();
        if (history != null) {
            int start = Math.max(0, history.size() - MAX_HISTORY);
            for (int i = start; i < history.size(); i++) {
                Map<String, String> item = history.get(i);
                if (item == null) {
                    continue;
                }
                String content = item.get("content");
                if (content == null || content.isBlank()) {
                    continue;
                }
                if (content.length() > MAX_HISTORY_LENGTH) {
                    content = content.substring(0, MAX_HISTORY_LENGTH);
                }
                String role = "user".equals(item.get("role")) ? "user" : "assistant";
                messages.add(Map.of("role", role, "content", content));
            }
        }
        messages.add(Map.of("role", "user", "content", message));
        return messages;
    }

    /** 降级：按关键词匹配启用话术，未命中取日常问候话术 */
    private String fallback(String message) {
        try {
            List<AiCompanionScript> scripts = scriptService.listEnabled();
            if (!scripts.isEmpty()) {
                for (AiCompanionScript script : scripts) {
                    String keywords = script.getKeyword();
                    if (keywords == null || keywords.isBlank() || script.getContent() == null) {
                        continue;
                    }
                    for (String keyword : keywords.split("[,，、\\s]+")) {
                        if (!keyword.isBlank() && message.contains(keyword)) {
                            return script.getContent();
                        }
                    }
                }
                return scripts.stream()
                        .filter(s -> "GREETING".equals(s.getScene()))
                        .findFirst()
                        .orElse(scripts.get(0))
                        .getContent();
            }
        } catch (Exception e) {
            log.warn("读取陪伴话术失败: {}", e.getMessage());
        }
        return "孩子，我在这儿呢。今天想和我聊点什么呀？";
    }

    /** 拼接省市区 */
    private String joinRegion(SysUser user) {
        StringBuilder region = new StringBuilder();
        if (user.getProvince() != null) {
            region.append(user.getProvince());
        }
        if (user.getCity() != null && !user.getCity().equals(user.getProvince())) {
            region.append(user.getCity());
        }
        if (user.getDistrict() != null) {
            region.append(user.getDistrict());
        }
        return region.toString();
    }

    /** 当前时段 */
    private String period() {
        int hour = LocalTime.now().getHour();
        if (hour < 6) {
            return "深夜";
        }
        if (hour < 9) {
            return "清晨";
        }
        if (hour < 12) {
            return "上午";
        }
        if (hour < 14) {
            return "中午";
        }
        if (hour < 18) {
            return "下午";
        }
        return "晚上";
    }
}
