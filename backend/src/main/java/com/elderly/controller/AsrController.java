package com.elderly.controller;

import com.elderly.common.BizException;
import com.elderly.common.Result;
import com.elderly.service.impl.AsrService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.Map;

/**
 * 语音识别兜底接口：手机系统识别不可用时，前端录音后上传到这里识别。
 */
@RestController
@RequestMapping("/api/asr")
@RequiredArgsConstructor
public class AsrController {

    private static final long MAX_SIZE = 10 * 1024 * 1024L;

    private final AsrService asrService;

    @PostMapping("/transcribe")
    public Result<Map<String, String>> transcribe(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BizException("请先录音");
        }
        if (file.getSize() > MAX_SIZE) {
            throw new BizException("录音太长了，请说短一点");
        }
        try {
            return Result.success(Map.of("text", asrService.transcribe(file.getBytes())));
        } catch (IOException e) {
            throw new BizException("录音读取失败，请重试");
        }
    }
}
