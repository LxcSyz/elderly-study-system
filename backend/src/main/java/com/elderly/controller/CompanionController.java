package com.elderly.controller;

import com.elderly.common.Result;
import com.elderly.common.SecurityUtil;
import com.elderly.dto.CompanionChatDTO;
import com.elderly.entity.AiCompanionScript;
import com.elderly.service.impl.CompanionChatService;
import com.elderly.service.impl.CompanionScriptService;
import com.elderly.service.impl.DailyTipService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * AI 数字陪伴：老人端聊天与话术取用，管理端维护人设与话术
 */
@RestController
@RequestMapping("/api/companion")
@RequiredArgsConstructor
public class CompanionController {

    private final CompanionScriptService scriptService;
    private final DailyTipService dailyTipService;
    private final CompanionChatService chatService;

    /** 老人端：AI 陪伴聊天（温柔人设调 DeepSeek，多轮对话，失败降级话术） */
    @PostMapping("/chat")
    public Result<Map<String, String>> chat(@Valid @RequestBody CompanionChatDTO dto) {
        return Result.success(chatService.chat(
                SecurityUtil.getCurrentUserId(), dto.getMessage(), dto.getHistory()));
    }

    /** 管理端：读取陪伴人设提示词 */
    @GetMapping("/admin/prompt")
    @PreAuthorize("hasAnyRole('ADMIN','COURSE_MANAGER')")
    public Result<Map<String, String>> adminGetPrompt() {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("prompt", chatService.getPrompt());
        data.put("defaultPrompt", chatService.getDefaultPrompt());
        return Result.success(data);
    }

    /** 管理端：保存陪伴人设提示词（留空回退内置默认） */
    @PostMapping("/admin/prompt")
    @PreAuthorize("hasAnyRole('ADMIN','COURSE_MANAGER')")
    public Result<Void> adminSavePrompt(@RequestBody Map<String, String> body) {
        chatService.savePrompt(body.get("prompt"));
        return Result.success();
    }

    /** 老人端：今日贴心推荐（基于个人学习数据动态生成，Spark 推荐结果优先） */
    @GetMapping("/daily-tip")
    public Result<Map<String, Object>> dailyTip() {
        return Result.success(dailyTipService.build(SecurityUtil.getCurrentUserId()));
    }

    /** 老人端：全部启用话术（陪伴页分组展示与收听） */
    @GetMapping("/list")
    public Result<List<AiCompanionScript>> list() {
        return Result.success(scriptService.listEnabled());
    }

    /** 老人端：按场景取话术 */
    @GetMapping("/scene")
    public Result<List<AiCompanionScript>> scene(@RequestParam String scene) {
        return Result.success(scriptService.listByScene(scene));
    }

    /** 管理端：全部话术 */
    @GetMapping("/admin/list")
    @PreAuthorize("hasAnyRole('ADMIN','COURSE_MANAGER')")
    public Result<List<AiCompanionScript>> adminList(@RequestParam(required = false) String scene) {
        return Result.success(scriptService.adminList(scene));
    }

    @PostMapping("/admin/save")
    @PreAuthorize("hasAnyRole('ADMIN','COURSE_MANAGER')")
    public Result<Void> save(@RequestBody AiCompanionScript script) {
        scriptService.save(script);
        return Result.success();
    }

    @DeleteMapping("/admin/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public Result<Void> delete(@PathVariable Long id) {
        scriptService.delete(id);
        return Result.success();
    }
}
