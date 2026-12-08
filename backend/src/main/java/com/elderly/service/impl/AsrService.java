package com.elderly.service.impl;

import com.elderly.common.BizException;
import com.elderly.config.AsrConfig;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

/**
 * 语音识别服务：把录音转发给本地 FunASR 服务，返回识别文字。
 * 本地服务未启动或识别失败时抛出中文提示，前端降级为打字输入。
 */
@Slf4j
@Service
public class AsrService {

    private final AsrConfig config;
    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public AsrService(AsrConfig config, @Qualifier("asrRestTemplate") RestTemplate restTemplate) {
        this.config = config;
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
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType("audio/wav"));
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
}
