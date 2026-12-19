package com.elderly.service.impl;

import com.elderly.config.ChatTtsConfig;
import com.elderly.entity.CourseInfo;
import com.elderly.mapper.*;
import com.elderly.service.TtsService;
import com.elderly.util.TtsSegments;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.*;

class TtsPrewarmServiceTest {
    @Test void startupRetriesWhileIndependentModelIsStillLoading() {
        var tts = mock(TtsService.class);
        var config = new ChatTtsConfig();
        config.setStartupWarmup(true);
        when(tts.generate(anyString(), isNull(), eq("default"), isNull(), isNull(), isNull()))
                .thenThrow(new IllegalStateException("model loading"))
                .thenReturn("/uploads/tts/warm.wav");
        var service = new TtsPrewarmService(null, null, null, null, tts, null, config);
        try {
            service.onReady();
            verify(tts, timeout(5000).times(2)).generate(anyString(), isNull(), eq("default"), isNull(), isNull(), isNull());
        } finally { service.shutdown(); }
    }

    @Test void prewarmsActualTutorialSegmentsForAllThreeSpeeds() throws Exception {
        var courses = mock(CourseInfoMapper.class);
        var messages = mock(UserMessageMapper.class);
        var scripts = mock(AiCompanionScriptMapper.class);
        var prizes = mock(PrizeMapper.class);
        var tts = mock(TtsService.class);
        var settings = mock(SysConfigService.class);
        when(settings.get("tts_default_voice", "default")).thenReturn("female");
        CourseInfo course = new CourseInfo(); course.setId(3L); course.setTitle("视频通话"); course.setContent("旧正文");
        when(courses.selectList(any())).thenReturn(List.of(course));
        when(messages.selectList(any())).thenReturn(List.of());
        when(scripts.selectList(any())).thenReturn(List.of());
        when(prizes.selectList(any())).thenReturn(List.of());
        var service = new TtsPrewarmService(courses, messages, scripts, prizes, tts, settings, new ChatTtsConfig());
        try {
            service.start("default");
            long deadline = System.nanoTime() + 3_000_000_000L;
            while (service.isRunning() && System.nanoTime() < deadline) Thread.sleep(10);
            assertFalse(service.isRunning());
            assertEquals(0, service.progress().get("failed"));
            assertEquals(service.progress().get("total"), service.progress().get("done"));
            try (var in = new ClassPathResource("tts/course-tutorials.json").getInputStream()) {
                var tutorial = new ObjectMapper().readTree(in).path("3");
                String text = TtsPrewarmService.toListenText(course, tutorial);
                assertTrue(text.contains("第1步，"));
                assertFalse(text.contains("旧正文"));
                for (String part : TtsSegments.split(text)) {
                    for (double speed : List.of(0.8, 1.0, 1.3))
                        verify(tts).generate(part, speed, "female", null, null, null);
                }
            }
        } finally { service.shutdown(); }
    }

    @Test void edgeVoicesPrewarmOnlyStandardSpeedAndSupportCommaList() throws Exception {
        var courses = mock(CourseInfoMapper.class);
        var messages = mock(UserMessageMapper.class);
        var scripts = mock(AiCompanionScriptMapper.class);
        var prizes = mock(PrizeMapper.class);
        var tts = mock(TtsService.class);
        var settings = mock(SysConfigService.class);
        when(courses.selectList(any())).thenReturn(List.of());
        when(messages.selectList(any())).thenReturn(List.of());
        when(scripts.selectList(any())).thenReturn(List.of());
        when(prizes.selectList(any())).thenReturn(List.of());
        var service = new TtsPrewarmService(courses, messages, scripts, prizes, tts, settings, new ChatTtsConfig());
        try {
            service.start("edge:dongbei,edge:cantonese");
            long deadline = System.nanoTime() + 3_000_000_000L;
            while (service.isRunning() && System.nanoTime() < deadline) Thread.sleep(10);
            assertFalse(service.isRunning());
            assertEquals(0, service.progress().get("failed"));
            // 1 条演示提醒 × 2 个在线音色 × 1 档标准语速 = 2
            assertEquals(2, service.progress().get("total"));
            assertEquals(2, service.progress().get("done"));
            verify(tts).generate(anyString(), eq(1.0), eq("edge:dongbei"), isNull(), isNull(), isNull());
            verify(tts).generate(anyString(), eq(1.0), eq("edge:cantonese"), isNull(), isNull(), isNull());
            verify(tts, never()).generate(anyString(), eq(0.8), anyString(), any(), any(), any());
            verify(tts, never()).generate(anyString(), eq(1.3), anyString(), any(), any(), any());
        } finally { service.shutdown(); }
    }
}
