package com.elderly.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.elderly.config.TtsVoices;
import com.elderly.config.ChatTtsConfig;
import com.elderly.util.TtsSegments;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ClassPathResource;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import com.elderly.entity.AiCompanionScript;
import com.elderly.entity.CourseInfo;
import com.elderly.entity.Prize;
import com.elderly.entity.UserMessage;
import com.elderly.mapper.AiCompanionScriptMapper;
import com.elderly.mapper.CourseInfoMapper;
import com.elderly.mapper.PrizeMapper;
import com.elderly.mapper.UserMessageMapper;
import com.elderly.service.TtsService;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * 老人端语音统一预热服务：
 * 把老人界面可枚举的朗读内容（课程正文/课程简介、消息通知、
 * 陪伴话术、积分奖品）按选定音色提前合成到 uploads/tts 缓存，
 * 老人点击“听全文/点读”时直接命中缓存秒播，无需等待生成。
 * 单线程串行执行（本地 ChatTTS 单实例同时合成一条最稳），全程异步不阻塞接口。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class TtsPrewarmService {

    private final CourseInfoMapper courseInfoMapper;
    private final UserMessageMapper userMessageMapper;
    private final AiCompanionScriptMapper aiCompanionScriptMapper;
    private final PrizeMapper prizeMapper;
    private final TtsService ttsService;
    private final SysConfigService sysConfigService;
    private final ChatTtsConfig chatTtsConfig;

    /** 不阻塞网站启动；生产环境可选择仅模型预热或同时预生成固定内容。 */
    @EventListener(ApplicationReadyEvent.class)
    public void onReady() {
        if (!chatTtsConfig.isStartupWarmup() && !chatTtsConfig.isPrewarmOnStartup()) return;
        executor.submit(() -> {
            try {
                if (chatTtsConfig.isStartupWarmup()) {
                    // 独立服务可能仍在加载模型，给它一个启动宽限期。
                    long deadline = System.nanoTime()
                            + java.util.concurrent.TimeUnit.MILLISECONDS.toNanos(chatTtsConfig.getDirectStartupTimeout());
                    while (!Thread.currentThread().isInterrupted()) {
                        try {
                            ttsService.generate("您好，语音服务已准备好。", null, "default", null, null, null);
                            break;
                        } catch (Exception e) {
                            if (System.nanoTime() >= deadline) throw e;
                            Thread.sleep(3000);
                        }
                    }
                    if (Thread.currentThread().isInterrupted()) return;
                }
                if (chatTtsConfig.isPrewarmOnStartup() && !running) start("default");
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            } catch (Exception e) {
                log.error("TTS 启动预热失败，可通过管理端重试", e);
            }
        });
    }

    /** 在线 edge-tts 预热并发度（兼顾提速与避免微软接口限流） */
    private static final int EDGE_PREWARM_CONCURRENCY = 3;

    /** 预热执行线程：主调度线程单线程运行，本地 ChatTTS 严格串行，在线 edge-tts 内部按 3 路并发 */
    private final ExecutorService executor =
            Executors.newSingleThreadExecutor(r -> {
                Thread t = new Thread(r, "tts-prewarm");
                t.setDaemon(true);
                return t;
            });

    // ===== 进度状态（内存即可，重启后为空，管理员重新触发预热即可）=====
    private volatile boolean running = false;
    /** 标记本次预热是否被手动中断（区别于正常完成），决定前端展示“继续预热” */
    private volatile boolean stopped = false;
    private final AtomicInteger total = new AtomicInteger(0);
    /** 已处理 = 已跳过缓存 + 新生成 */
    private final AtomicInteger done = new AtomicInteger(0);
    /** pre-exists 命中已有缓存的条目数（未触发合成逻辑） */
    private final AtomicInteger skipped = new AtomicInteger(0);
    private final AtomicInteger failed = new AtomicInteger(0);
    private volatile String currentLabel = "";
    private volatile String voiceMode = "";
    private volatile LocalDateTime startedAt;
    private volatile LocalDateTime finishedAt;
    /** 最近若干条失败原因，供管理端展示 */
    private final List<String> errors = java.util.Collections.synchronizedList(new ArrayList<>());
    private static final int MAX_ERRORS = 20;

    @PreDestroy
    public void shutdown() {
        executor.shutdownNow();
    }

    public boolean isRunning() {
        return running;
    }

    /**
     * 中断正在进行的预热。已生成的音频缓存全部保留，
     * 重新调用 start() 时 TtsService 会命中缓存自动跳过，从中断点继续。
     */
    public synchronized void stop() {
        if (!running) {
            return;
        }
        stopped = true;
        running = false;
        currentLabel = "已停止";
        finishedAt = LocalDateTime.now();
        log.info("TTS 预热被手动中断：已完成 {}/{}，失败 {}", done.get(), total.get(), failed.get());
    }

    /** 当前进度快照 */
    public Map<String, Object> progress() {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("running", running);
        m.put("stopped", stopped);
        m.put("total", total.get());
        m.put("done", done.get());
        m.put("skipped", skipped.get());
        m.put("generated", done.get() - skipped.get());
        m.put("failed", failed.get());
        m.put("currentLabel", currentLabel);
        m.put("voiceMode", voiceMode);
        m.put("startedAt", startedAt);
        m.put("finishedAt", finishedAt);
        synchronized (errors) {
            m.put("errors", new ArrayList<>(errors));
        }
        return m;
    }

    /**
     * 启动一次预热（已在运行时拒绝）。
     *
     * @param mode 音色范围：default=系统默认音色；local=全部本地普通话音色；
     *             all=全部音色（含在线 edge 方言，耗时很长且需联网）；
     *             其他值当作具体音色 key（如 edge:dongbei）
     */
    public synchronized void start(String mode) {
        if (running) {
            throw new IllegalStateException("预热任务正在执行中");
        }
        List<String> voices = resolveVoices(mode);
        // 先在调用线程收集条目（快），再异步合成
        List<Map.Entry<String, String>> items = collectItems();
        int variants = voices.stream().mapToInt(v -> speedVariants(v).size()).sum();
        // stopped==true 表示用户点的是“继续预热”，保留上次的 done/failed/errors，
        // 让进度从上次停下的位置继续累计，前端显示不会出现 0% 跳变。
        boolean resume = stopped;
        stopped = false;
        running = true;
        total.set(items.size() * variants);
        if (!resume) {
            done.set(0);
            skipped.set(0);
            failed.set(0);
            errors.clear();
        }
        currentLabel = resume ? "从中断点恢复中" : "排队中";
        this.voiceMode = mode == null || mode.isBlank() ? "default" : mode;
        startedAt = resume && startedAt != null ? startedAt : LocalDateTime.now();
        finishedAt = null;
        log.info("TTS 预热开始：{} 条文本，音色×语速共 {} 个版本，合计 {} 项",
                items.size(), variants, total.get());
        executor.submit(() -> run(items, voices));
    }

    /** 解析音色范围：支持 default / local / dialects / all / 单个或逗号分隔多个音色 key */
    private List<String> resolveVoices(String mode) {
        if (mode == null || mode.isBlank() || "default".equalsIgnoreCase(mode)) {
            return List.of(sysConfigService.get("tts_default_voice", "default"));
        }
        String trimmed = mode.trim();
        if ("local".equalsIgnoreCase(trimmed)) {
            return TtsVoices.PACKS.get(0).get("voices") instanceof List<?> list
                    ? list.stream().map(v -> (String) ((Map<?, ?>) v).get("key")).toList()
                    : List.of("default");
        }
        if ("dialects".equalsIgnoreCase(trimmed)) {
            return TtsVoices.dialectKeys();
        }
        if ("all".equalsIgnoreCase(trimmed)) {
            return TtsVoices.allKeys();
        }
        // 支持单个或逗号分隔多个显式音色 key（如 edge:dongbei,edge:cantonese），逐一校验白名单防止注入
        List<String> all = TtsVoices.allKeys();
        List<String> picked = new ArrayList<>();
        for (String raw : trimmed.split(",")) {
            String key = raw.trim();
            if (key.isEmpty()) {
                continue;
            }
            if (!all.contains(key)) {
                throw new IllegalArgumentException("无效的音色: " + key);
            }
            if (!picked.contains(key)) {
                picked.add(key);
            }
        }
        if (picked.isEmpty()) {
            throw new IllegalArgumentException("无效的音色: " + mode);
        }
        return picked;
    }

    /** 收集老人端全部可朗读文本，条目 = 标签(展示用) -> 文本(与前端拼接完全一致) */
    private List<Map.Entry<String, String>> collectItems() {
        // 文本去重：不同入口可能出现相同句子，只合成一次
        Map<String, String> unique = new LinkedHashMap<>();
        addItem(unique, "演示提醒", "欢迎使用老年数字素养学习系统，点击任意文字即可收听语音朗读。");

        // 1. 课程：学习页“听全文”（正文，与 Study.vue listenText 一致）+ 详情页标题简介
        List<CourseInfo> courses = courseInfoMapper.selectList(
                new QueryWrapper<CourseInfo>().eq("status", 1).orderByAsc("id"));
        JsonNode tutorials;
        try (var input = new ClassPathResource("tts/course-tutorials.json").getInputStream()) {
            tutorials = new ObjectMapper().readTree(input);
        } catch (Exception e) {
            throw new IllegalStateException("课程朗读共享资源加载失败", e);
        }
        for (CourseInfo c : courses) {
            String body = toListenText(c, tutorials.path(String.valueOf(c.getId())));
            if (!body.isBlank()) {
                addItem(unique, "课程正文《" + c.getTitle() + "》", body);
            }
            String intro = (c.getIntro() == null || c.getIntro().isBlank())
                    ? "暂无简介" : c.getIntro().trim();
            addItem(unique, "课程简介《" + c.getTitle() + "》",
                    (c.getTitle() == null ? "" : c.getTitle().trim()) + "。" + intro);
        }

        // 2. 用户消息通知：Messages 页 title + content
        List<UserMessage> messages = userMessageMapper.selectList(
                new QueryWrapper<UserMessage>().orderByDesc("id"));
        for (UserMessage m : messages) {
            String title = m.getTitle() == null ? "" : m.getTitle().trim();
            String content = m.getContent() == null ? "" : m.getContent().trim();
            if (title.isEmpty() && content.isEmpty()) {
                continue;
            }
            addItem(unique, "消息：" + (title.isEmpty() ? content.substring(0, Math.min(12, content.length())) : title),
                    title + (title.isEmpty() ? "" : "。") + content);
        }

        // 4. AI 陪伴话术：Companion 页直接朗读 content
        List<AiCompanionScript> scripts = aiCompanionScriptMapper.selectList(
                new QueryWrapper<AiCompanionScript>().eq("enabled", 1).orderByAsc("sort"));
        for (AiCompanionScript s : scripts) {
            if (s.getContent() != null && !s.getContent().isBlank()) {
                addItem(unique, "陪伴话术：" + (s.getTitle() == null ? s.getId() : s.getTitle()),
                        s.getContent().trim());
            }
        }

        // 5. 积分奖品：Prizes 页 name + description
        List<Prize> prizes = prizeMapper.selectList(
                new QueryWrapper<Prize>().eq("status", 1).orderByAsc("points_cost"));
        for (Prize p : prizes) {
            String desc = (p.getDescription() == null || p.getDescription().isBlank())
                    ? "积分专享福利" : p.getDescription().trim();
            addItem(unique, "奖品《" + p.getName() + "》",
                    (p.getName() == null ? "" : p.getName().trim()) + "。" + desc);
        }
        return new ArrayList<>(unique.entrySet());
    }

    /** 与前端 Study.vue listenText 完全一致：去 HTML 标签、合并空白、空则回退简介/标题 */
    static String toListenText(CourseInfo course, JsonNode tutorial) {
        if (!tutorial.isMissingNode() && !tutorial.isNull()) {
            List<String> parts = new ArrayList<>();
            parts.add(tutorial.path("goal").asText());
            parts.add(tutorial.path("preparation").asText());
            int index = 1;
            for (JsonNode step : tutorial.path("steps")) {
                parts.add("第" + index++ + "步，" + step.path("title").asText() + "。"
                        + step.path("action").asText() + "。" + step.path("check").asText());
            }
            parts.add(tutorial.path("warning").asText());
            parts.add(tutorial.path("practice").asText());
            return String.join("。", parts);
        }
        String text = course.getContent() == null ? "" : course.getContent()
                .replaceAll("<[^>]+>", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (text.isEmpty() && course.getIntro() != null) {
            text = course.getIntro().trim();
        }
        if (text.isEmpty() && course.getTitle() != null) {
            text = course.getTitle().trim();
        }
        return text;
    }

    private static void addItem(Map<String, String> unique, String label, String text) {
        if (text == null || text.isBlank()) {
            return;
        }
        unique.putIfAbsent(text, label);
    }

    /**
     * 预热执行：
     * - 本地 ChatTTS 音色严格串行（避免并发推理压垮本地服务/显存）；
     * - 在线 edge-tts 音色仅预热标准语速（1.0x）并启用 3 路并发提速；
     * - 单条失败不影响后续；已缓存条目通过 exists() 自动跳过。
     */
    private void run(List<Map.Entry<String, String>> items, List<String> voices) {
        try {
            List<String> localVoices = voices.stream().filter(v -> !isEdgeVoice(v)).toList();
            List<String> edgeVoices = voices.stream().filter(TtsPrewarmService::isEdgeVoice).toList();

            // 1. 本地音色：严格串行
            for (Map.Entry<String, String> item : items) {
                for (String voice : localVoices) {
                    for (Double speed : speedVariants(voice)) {
                        if (!running || Thread.currentThread().isInterrupted()) {
                            return;
                        }
                        prewarmOne(item, voice, speed);
                    }
                }
            }

            // 2. 在线 edge-tts 音色：3 路并发（仅标准语速）
            if (!edgeVoices.isEmpty() && running && !Thread.currentThread().isInterrupted()) {
                ExecutorService edgePool = Executors.newFixedThreadPool(EDGE_PREWARM_CONCURRENCY, r -> {
                    Thread t = new Thread(r, "tts-prewarm-edge");
                    t.setDaemon(true);
                    return t;
                });
                try {
                    List<java.util.concurrent.Future<?>> futures = new ArrayList<>();
                    for (String voice : edgeVoices) {
                        for (Map.Entry<String, String> item : items) {
                            for (Double speed : speedVariants(voice)) {
                                futures.add(edgePool.submit(() -> {
                                    if (!running || Thread.currentThread().isInterrupted()) {
                                        return;
                                    }
                                    prewarmOne(item, voice, speed);
                                }));
                            }
                        }
                    }
                    for (java.util.concurrent.Future<?> f : futures) {
                        if (!running || Thread.currentThread().isInterrupted()) {
                            break;
                        }
                        try {
                            f.get();
                        } catch (InterruptedException e) {
                            Thread.currentThread().interrupt();
                            break;
                        } catch (Exception ignore) {
                            // 单条异常已在 prewarmOne 内部记录
                        }
                    }
                } finally {
                    edgePool.shutdownNow();
                }
            }

            log.info("TTS 预热完成：已处理 {}（跳过缓存 {}，新生成 {}），失败 {}，共 {}",
                    done.get(), skipped.get(), done.get() - skipped.get() - failed.get(),
                    failed.get(), total.get());
        } finally {
            if (stopped) {
                currentLabel = "已停止";
                // finishedAt 已在 stop() 中记录，保持中断时刻；
                // stopped 保持 true，直到下次 start() 重置，前端据此展示“继续预热”
            } else {
                currentLabel = failed.get() > 0 ? "完成（有失败项）" : "全部完成";
                finishedAt = LocalDateTime.now();
            }
            running = false;
        }
    }

    private void prewarmOne(Map.Entry<String, String> item, String voice, Double speed) {
        String sp = speedLabel(speed);
        currentLabel = item.getValue() + "（" + voice + (sp.isEmpty() ? "" : "·" + sp) + "）";
        try {
            List<String> segments = TtsSegments.split(item.getKey());
            boolean allCached = true;
            for (String segment : segments) {
                if (!running || Thread.currentThread().isInterrupted()) {
                    return;
                }
                if (ttsService.exists(segment, speed, voice, null, null, null)) {
                    continue; // 已缓存，跳过合成
                }
                allCached = false;
                ttsService.generate(segment, speed, voice, null, null, null);
            }
            if (allCached) {
                skipped.incrementAndGet();
            }
        } catch (Exception e) {
            failed.incrementAndGet();
            String err = item.getValue() + " [" + voice
                    + (sp.isEmpty() ? "" : "·" + sp) + "] " + e.getMessage();
            log.warn("TTS 预热失败：{}", err);
            synchronized (errors) {
                errors.add(err);
                if (errors.size() > MAX_ERRORS) {
                    errors.remove(0);
                }
            }
        } finally {
            done.incrementAndGet();
        }
    }

    private static boolean isEdgeVoice(String voice) {
        return voice != null && voice.startsWith("edge:");
    }

    /**
     * 预热语速档位：
     * - 在线 edge-tts 音色仅预热标准语速（1.0x），慢/快速在用户切换时按需生成并缓存，大幅缩短预热耗时；
     * - 本地音色保留三档（direct 模式三档复用同一 wav 缓存，HTTP 模式按参数区分缓存）。
     */
    private static List<Double> speedVariants(String voice) {
        if (isEdgeVoice(voice)) {
            return List.of(1.0);
        }
        return List.of(0.8, 1.0, 1.3);
    }

    private static String speedLabel(Double speed) {
        if (speed == null) {
            return "";
        }
        if (speed <= 0.85) {
            return "慢速";
        }
        if (speed >= 1.2) {
            return "快速";
        }
        return "标准";
    }
}
