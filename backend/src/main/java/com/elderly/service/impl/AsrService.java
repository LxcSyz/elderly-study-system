package com.elderly.service.impl;

import com.elderly.common.BizException;
import com.elderly.config.AsrConfig;
import com.elderly.config.ChatTtsConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;

/**
 * 语音识别服务：把录音转发给本地 FunASR 服务，返回识别文字。
 * 当启用 auto-start 且本地服务未运行时，首次调用会自动在后台拉起 tools/asr_server.py 并等待就绪。
 */
@Slf4j
@Service
public class AsrService {

    private final AsrConfig config;
    private final ChatTtsConfig chatTtsConfig;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /** 服务启动锁：防止并发请求同时拉起多个 FunASR 进程 */
    private final Object startLock = new Object();

    public AsrService(AsrConfig config,
                      ChatTtsConfig chatTtsConfig,
                      @Qualifier("asrRestTemplate") RestTemplate restTemplate) {
        this.config = config;
        this.chatTtsConfig = chatTtsConfig;
        this.restTemplate = restTemplate;
    }

    /**
     * 识别 16kHz 单声道 WAV 音频
     *
     * @param wav 录音字节
     * @return 识别出的文字
     */
    public String transcribe(byte[] wav) {
        if (!config.isEnabled()) {
            throw new BizException("语音识别暂未开启，请直接打字");
        }
        if (config.isAutoStart()) {
            ensureServerUp();
        }
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("audio/wav"));
        headers.setContentLength(wav.length);
        HttpEntity<byte[]> request = new HttpEntity<>(wav, headers);
        try {
            String body = restTemplate.postForObject(config.getUrl(), request, String.class);
            JsonNode node = objectMapper.readTree(body == null ? "{}" : body);
            String text = node.path("text").asText("").trim();
            if (text.isEmpty()) {
                throw new BizException("没有听清您说的话，请再说一遍或直接打字");
            }
            return text;
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("本地语音识别调用失败: {}", e.getMessage());
            throw new BizException("语音识别暂时不可用，请直接打字");
        }
    }

    /** 探活并在未运行时后台拉起 tools/asr_server.py */
    private void ensureServerUp() {
        if (isServerUp()) {
            return;
        }
        synchronized (startLock) {
            if (isServerUp()) {
                return;
            }
            Process process = spawnServer();
            long deadline = System.currentTimeMillis() + config.getStartupTimeout();
            while (System.currentTimeMillis() < deadline) {
                try {
                    Thread.sleep(2000);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    throw new BizException("语音识别服务启动被中断");
                }
                if (isServerUp()) {
                    log.info("ASR 本地服务已就绪");
                    return;
                }
                if (process != null && !process.isAlive()) {
                    log.warn("ASR 本地服务启动进程提前退出，exitCode={}", process.exitValue());
                    throw new BizException("语音识别服务启动失败，请查看 logs/asr-server.log");
                }
            }
            throw new BizException("语音识别服务启动超时，请稍后再试");
        }
    }

    /** 探活：GET /ping */
    private boolean isServerUp() {
        try {
            SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
            factory.setConnectTimeout(2000);
            factory.setReadTimeout(2000);
            RestTemplate ping = new RestTemplate(factory);
            ResponseEntity<String> resp = ping.getForEntity(resolvePingUrl(config.getUrl()), String.class);
            return resp.getStatusCode().is2xxSuccessful();
        } catch (Exception e) {
            return false;
        }
    }

    /** 后台拉起 asr_server.py（进程独立存活，模型只加载一次） */
    private Process spawnServer() {
        try {
            Path script = resolveScriptPath(config.getScript());
            if (!Files.exists(script)) {
                throw new BizException("ASR 服务脚本不存在: " + script);
            }
            String python = resolvePythonExecutable();
            List<String> cmd = List.of(
                    python,
                    script.toAbsolutePath().normalize().toString(),
                    "--port", String.valueOf(config.getPort()));
            log.info("拉起 ASR 本地服务: {}", String.join(" ", cmd));
            Path logDir = Paths.get("logs");
            Files.createDirectories(logDir);
            ProcessBuilder pb = new ProcessBuilder(cmd);
            pb.redirectErrorStream(true);
            pb.redirectOutput(ProcessBuilder.Redirect.appendTo(logDir.resolve("asr-server.log").toFile()));
            return pb.start();
        } catch (BizException e) {
            throw e;
        } catch (Exception e) {
            log.warn("拉起 ASR 本地服务失败: {}", e.getMessage());
            throw new BizException("语音识别服务启动失败");
        }
    }

    private String resolvePythonExecutable() {
        if (config.getPython() != null && !config.getPython().isBlank()) {
            return config.getPython().trim();
        }
        if (chatTtsConfig != null
                && chatTtsConfig.getDirectPython() != null
                && !chatTtsConfig.getDirectPython().isBlank()) {
            return chatTtsConfig.getDirectPython().trim();
        }
        return "python3";
    }

    static Path resolveScriptPath(String configuredScript) {
        Path direct = Paths.get(configuredScript);
        if (Files.exists(direct)) {
            return direct;
        }
        Path parent = Paths.get("..").resolve(configuredScript);
        if (Files.exists(parent)) {
            return parent;
        }
        return direct;
    }

    static String resolvePingUrl(String transcribeUrl) {
        String base = (transcribeUrl == null ? "" : transcribeUrl.trim()).replaceAll("/+$", "");
        if (base.endsWith("/transcribe")) {
            return base.substring(0, base.length() - "/transcribe".length()) + "/ping";
        }
        return base + "/ping";
    }
}
