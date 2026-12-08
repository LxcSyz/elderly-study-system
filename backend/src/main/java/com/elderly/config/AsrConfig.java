package com.elderly.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestTemplate;

/**
 * 本地 FunASR 语音识别服务配置。默认连接本机 10096 端口，不依赖外部云服务。
 */
@Data
@Configuration
@ConfigurationProperties(prefix = "asr")
public class AsrConfig {

    /** 是否启用语音识别兜底 */
    private boolean enabled = true;

    /** 本地 FunASR 服务识别接口 */
    private String url = "http://127.0.0.1:10096/transcribe";

    private int connectTimeout = 3000;

    /** 单次识别超时（毫秒），本地模型首次加载较慢 */
    private int readTimeout = 60000;

    /** ASR 专用 RestTemplate（带超时，避免录音上传后长时间挂起） */
    @Bean("asrRestTemplate")
    public RestTemplate asrRestTemplate() {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(connectTimeout);
        factory.setReadTimeout(readTimeout);
        return new RestTemplate(factory);
    }
}
