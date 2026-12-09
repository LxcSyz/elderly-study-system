package com.elderly.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.elderly.common.BizException;
import com.elderly.common.SecurityUtil;
import com.elderly.config.TtsVoices;
import com.elderly.entity.CourseCategory;
import com.elderly.entity.CourseInfo;
import com.elderly.entity.StudyLog;
import com.elderly.entity.StudyRecord;
import com.elderly.mapper.CourseCategoryMapper;
import com.elderly.mapper.CourseInfoMapper;
import com.elderly.mapper.StudyLogMapper;
import com.elderly.mapper.StudyRecordMapper;
import com.elderly.service.CourseService;
import com.elderly.util.ChatTtsUtil;
import jakarta.annotation.PreDestroy;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 课程服务实现
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CourseServiceImpl implements CourseService {

    private final CourseCategoryMapper courseCategoryMapper;
    private final CourseInfoMapper courseInfoMapper;
    private final StudyRecordMapper studyRecordMapper;
    private final StudyLogMapper studyLogMapper;
    private final ChatTtsUtil chatTtsUtil;
    private final FavoriteService favoriteService;
    private final CourseQuizService courseQuizService;

    /** 课程语音预生成队列：课程保存后后台生成音频（不阻塞保存请求） */
    private final ExecutorService ttsPregenExecutor =
            Executors.newSingleThreadExecutor(r -> new Thread(r, "tts-course-pregen"));

    @PreDestroy
    public void shutdown() {
        ttsPregenExecutor.shutdownNow();
    }

    /** 与前端 Study.vue listenText 完全一致的文本转换：去 HTML 标签、合并空白 */
    static String toListenText(CourseInfo course) {
        String text = course.getContent() == null ? "" : course.getContent()
                .replaceAll("<[^>]+>", " ")
                .replaceAll("\\s+", " ")
                .trim();
        if (text.isEmpty() && course.getIntro() != null) {
            text = course.getIntro();
        }
        if (text.isEmpty() && course.getTitle() != null) {
            text = course.getTitle();
        }
        return text;
    }

    /** 后台预生成课程朗读音频（全部音色：普通话+方言），已有缓存时秒回无副作用 */
    private void pregenTtsAsync(Long courseId) {
        ttsPregenExecutor.submit(() -> {
            try {
                CourseInfo fresh = courseInfoMapper.selectById(courseId);
                if (fresh == null || fresh.getStatus() == null || fresh.getStatus() != 1) {
                    return;
                }
                String text = toListenText(fresh);
                if (text.isEmpty()) {
                    return;
                }
                // 逐个音色预生成：学员切换任一语音包即可秒播；单个音色失败（如方言需联网）不影响其他
                for (String voice : TtsVoices.allKeys()) {
                    try {
                        chatTtsUtil.generate(text, null, voice, null, null, null);
                    } catch (Exception e) {
                        log.warn("课程语音预生成失败 courseId={} voice={}: {}", courseId, voice, e.getMessage());
                    }
                }
            } catch (Exception e) {
                log.warn("课程语音预生成失败 courseId={}: {}", courseId, e.getMessage());
            }
        });
    }

    @Override
    public List<CourseCategory> listAllCategories() {
        return courseCategoryMapper.selectList(
                new QueryWrapper<CourseCategory>().orderByAsc("sort"));
    }

    @Override
    public List<CourseCategory> listCategoryTree() {
        List<CourseCategory> all = courseCategoryMapper.selectList(
                new QueryWrapper<CourseCategory>().orderByAsc("sort"));
        Map<Long, List<CourseCategory>> childrenMap = all.stream()
                .collect(Collectors.groupingBy(c -> c.getParentId() == null ? 0L : c.getParentId()));
        List<CourseCategory> tree = childrenMap.getOrDefault(0L, new ArrayList<>());
        buildCategoryTree(tree, childrenMap);
        return tree;
    }

    /** 递归挂载子分类 */
    private void buildCategoryTree(List<CourseCategory> nodes, Map<Long, List<CourseCategory>> childrenMap) {
        for (CourseCategory node : nodes) {
            node.setChildren(childrenMap.getOrDefault(node.getId(), new ArrayList<>()));
            buildCategoryTree(node.getChildren(), childrenMap);
        }
    }

    @Override
    public void addCategory(CourseCategory category) {
        if (category.getCategoryName() == null || category.getCategoryName().isEmpty()) {
            throw new BizException("分类名称不能为空");
        }
        if (category.getParentId() == null) {
            category.setParentId(0L);
        }
        if (category.getStatus() == null) {
            category.setStatus(1);
        }
        if (category.getSort() == null) {
            category.setSort(0);
        }
        courseCategoryMapper.insert(category);
    }

    @Override
    public void updateCategory(CourseCategory category) {
        if (category.getId() == null) {
            throw new BizException("分类ID不能为空");
        }
        if (courseCategoryMapper.selectById(category.getId()) == null) {
            throw new BizException("分类不存在");
        }
        courseCategoryMapper.updateById(category);
    }

    @Override
    public void deleteCategory(Long id) {
        if (courseCategoryMapper.selectById(id) == null) {
            throw new BizException("分类不存在");
        }
        Long childCount = courseCategoryMapper.selectCount(
                new QueryWrapper<CourseCategory>().eq("parent_id", id));
        if (childCount != null && childCount > 0) {
            throw new BizException("该分类下存在子分类，请先删除子分类");
        }
        Long courseCount = courseInfoMapper.selectCount(
                new QueryWrapper<CourseInfo>().eq("category_id", id));
        if (courseCount != null && courseCount > 0) {
            throw new BizException("该分类下存在课程，无法删除");
        }
        courseCategoryMapper.deleteById(id);
    }

    // ======================== 自动分类 ========================

    /** 关键词 -> 子分类ID 映射（ID 与 init_categories.sql 对应） */
    private static final Map<String, Long> KEYWORD_TO_CATEGORY = new LinkedHashMap<>() {{
        // 智能手机操作-基础操作(11)
        put("手机基础", 11L); put("开关机", 11L); put("音量", 11L); put("屏幕", 11L);
        put("输入法", 11L); put("拍照", 11L); put("相册", 11L); put("设置", 11L);
        put("字体大小", 11L); put("亮度", 11L); put("壁纸", 11L); put("闹钟", 11L);
        put("蓝牙", 11L); put("wifi", 11L); put(" wlan", 11L); put("热点", 11L);
        put("手机清理", 11L); put("下载应用", 11L); put("应用商店", 11L); put("卸载", 11L);
        // 智能手机操作-社交聊天(12)
        put("微信", 12L); put("聊天", 12L); put("语音通话", 12L); put("视频通话", 12L);
        put("朋友圈", 12L); put("qq", 12L); put("表情包", 12L); put("发送位置", 12L);
        put("群聊", 12L); put("公众号", 12L); put("小程序", 12L);
        // 智能手机操作-支付购物(13)
        put("支付宝", 13L); put("微信支付", 13L); put("扫码支付", 13L); put("付款码", 13L);
        put("网购", 13L); put("淘宝", 13L); put("京东", 13L); put("拼多多", 13L);
        put("外卖", 13L); put("美团", 13L); put("购物车", 13L); put("退款", 13L);
        // 智能手机操作-出行交通(14)
        put("导航", 14L); put("地图", 14L); put("公交", 14L); put("地铁", 14L);
        put("打车", 14L); put("滴滴", 14L); put("共享单车", 14L); put("高铁", 14L);
        put("火车票", 14L); put("机票", 14L); put("12306", 14L);
        // 生活服务-就医挂号(21)
        put("挂号", 21L); put("医院", 21L); put("就医", 21L); put("看病", 21L);
        put("体检", 21L); put("医保", 21L); put("电子健康卡", 21L); put("预约", 21L);
        // 生活服务-政务办事(22)
        put("政务", 22L); put("社保", 22L); put("公积金", 22L); put("养老金", 22L);
        put("退休", 22L); put("办事大厅", 22L); put("身份", 22L); put("户口", 22L);
        put("证件", 22L); put("认证", 22L); put("人脸识别", 22L); put("电子证照", 22L);
        // 生活服务-便民缴费(23)
        put("缴费", 23L); put("水电费", 23L); put("燃气费", 23L); put("宽带", 23L);
        put("话费充值", 23L); put("充话费", 23L); put("电费", 23L); put("水费", 23L);
        // 反诈防骗-电信诈骗(31)
        put("诈骗", 31L); put("骗", 31L); put("防骗", 31L); put("冒充", 31L);
        put("中奖", 31L); put("刷单", 31L); put("杀猪盘", 31L); put("电话诈骗", 31L);
        put("短信诈骗", 31L); put("链接", 31L); put("转账", 31L); put("验证码", 31L);
        put("银行卡", 31L); put("密码", 31L);
        // 反诈防骗-网络安全(32)
        put("网络安全", 32L); put("个人信息", 32L); put("隐私", 32L); put("杀毒", 32L);
        put("木马", 32L); put("钓鱼网站", 32L); put("隐私保护", 32L);
        // 健康养生-运动锻炼(41)
        put("运动", 41L); put("锻炼", 41L); put("太极", 41L); put("广场舞", 41L);
        put("散步", 41L); put("健身", 41L); put("拉伸", 41L); put("关节", 41L);
        // 健康养生-饮食营养(42)
        put("饮食", 42L); put("营养", 42L); put("养生", 42L); put("食疗", 42L);
        put("血压", 42L); put("血糖", 42L); put("糖尿病", 42L); put("补钙", 42L);
        // 休闲娱乐-影音娱乐(51)
        put("视频", 51L); put("抖音", 51L); put("快手", 51L); put("音乐", 51L);
        put("电影", 51L); put("电视", 51L); put("短视频", 51L); put("收音机", 51L);
        put("听书", 51L); put("k歌", 51L);
        // 休闲娱乐-兴趣爱好(52)
        put("书法", 52L); put("绘画", 52L); put("下棋", 52L); put("养花", 52L);
        put("种菜", 52L); put("手工", 52L); put("摄影", 52L); put("剪纸", 52L);
    }};

    /** 顶级兜底分类（关键词命中顶级但无子级精确匹配时用） */
    private static final Map<String, Long> KEYWORD_TO_TOP = new LinkedHashMap<>() {{
        put("手机", 1L); put("智能", 1L);
        put("挂号", 2L); put("政务", 2L); put("缴费", 2L);
        put("诈骗", 3L); put("骗", 3L); put("安全", 3L);
        put("健康", 4L); put("运动", 4L); put("养生", 4L);
        put("娱乐", 5L); put("休闲", 5L);
    }};

    @Override
    public Map<String, Integer> autoCategorize() {
        // 取所有分类 ID（确保引用的分类存在）
        List<CourseCategory> allCats = courseCategoryMapper.selectList(null);
        java.util.Set<Long> validIds = allCats.stream()
                .map(CourseCategory::getId).collect(java.util.stream.Collectors.toSet());

        // 取所有课程（包括已分类的，重新匹配以覆盖空分类）
        List<CourseInfo> courses = courseInfoMapper.selectList(null);
        int matched = 0;
        int unmatched = 0;

        for (CourseInfo course : courses) {
            String text = ((course.getTitle() == null ? "" : course.getTitle())
                    + " " + (course.getIntro() == null ? "" : course.getIntro())).toLowerCase();

            Long matchedId = null;
            // 优先匹配子分类关键词（精确）
            for (Map.Entry<String, Long> e : KEYWORD_TO_CATEGORY.entrySet()) {
                if (text.contains(e.getKey())) {
                    matchedId = e.getValue();
                    break;
                }
            }
            // 子分类未命中，尝试顶级兜底
            if (matchedId == null) {
                for (Map.Entry<String, Long> e : KEYWORD_TO_TOP.entrySet()) {
                    if (text.contains(e.getKey())) {
                        matchedId = e.getValue();
                        break;
                    }
                }
            }

            if (matchedId != null && validIds.contains(matchedId)) {
                if (!matchedId.equals(course.getCategoryId())) {
                    course.setCategoryId(matchedId);
                    courseInfoMapper.updateById(course);
                }
                matched++;
            } else {
                unmatched++;
            }
        }

        log.info("自动分类完成：扫描 {} 门课程，匹配 {}，未匹配 {}", courses.size(), matched, unmatched);
        Map<String, Integer> result = new HashMap<>();
        result.put("total", courses.size());
        result.put("matched", matched);
        result.put("unmatched", unmatched);
        return result;
    }

    @Override
    public Page<CourseInfo> pageCourses(long page, long size, Long categoryId, String keyword,
                                        Integer status, String province, String city) {
        QueryWrapper<CourseInfo> wrapper = new QueryWrapper<>();
        if (categoryId != null) {
            // 选中顶级分类时包含其所有子分类的课程（分类树为两级结构）
            List<Long> categoryIds = new ArrayList<>();
            categoryIds.add(categoryId);
            courseCategoryMapper.selectList(new QueryWrapper<CourseCategory>()
                            .eq("parent_id", categoryId))
                    .forEach(c -> categoryIds.add(c.getId()));
            wrapper.in("category_id", categoryIds);
        }
        if (keyword != null && !keyword.isEmpty()) {
            wrapper.like("title", keyword);
        }
        if (status != null) {
            wrapper.eq("status", status);
        }
        // 地区分层展示：全国通用(province IS NULL) + 绑定省份课程；传了市则进一步保留本市课程
        if (province != null && !province.isEmpty()) {
            wrapper.and(w -> {
                w.isNull("province").or().eq("province", province);
                if (city != null && !city.isEmpty()) {
                    w.and(w2 -> w2.isNull("city").or().eq("city", city));
                }
            });
        }
        wrapper.orderByDesc("id");
        Page<CourseInfo> result = courseInfoMapper.selectPage(new Page<>(page, size), wrapper);
        // 批量填充分类名称与当前用户收藏标记（消除 N+1 查询）
        List<CourseInfo> records = result.getRecords();
        if (!records.isEmpty()) {
            Set<Long> catIds = records.stream()
                    .map(CourseInfo::getCategoryId)
                    .filter(Objects::nonNull)
                    .collect(Collectors.toSet());
            Map<Long, String> catNameMap = catIds.isEmpty() ? Collections.emptyMap()
                    : courseCategoryMapper.selectBatchIds(catIds).stream()
                            .collect(Collectors.toMap(CourseCategory::getId, CourseCategory::getCategoryName, (a, b) -> a));
            Long userId = SecurityUtil.getCurrentUserId();
            Set<Long> favIds = userId == null ? Collections.emptySet()
                    : favoriteService.favoriteCourseIds(userId, records.stream().map(CourseInfo::getId).toList());
            for (CourseInfo c : records) {
                if (c.getCategoryId() != null) {
                    c.setCategoryName(catNameMap.get(c.getCategoryId()));
                }
                c.setFavorite(favIds.contains(c.getId()));
            }
        }
        return result;
    }

    private static final Pattern DANGEROUS_TAGS = Pattern.compile(
            "(?is)<(script|iframe|object|embed|style|form|meta|base)\\b[^>]*>.*?</\\1>|<(script|iframe|object|embed|style|form|meta|base)\\b[^>]*/?>");
    private static final Pattern EVENT_ATTRS = Pattern.compile(
            "(?is)\\s+on[a-z]+\\s*=\\s*(?:\"[^\"]*\"|'[^']*'|[^\\s>]+)");
    private static final Pattern JS_PROTOCOL = Pattern.compile(
            "(?is)(href|src)\\s*=\\s*([\"']?)\\s*(?:javascript|vbscript)\\s*:[^\"'\\s>]*\\2");

    /** 服务端富文本安全清洗：移除脚本标签、内联事件与危险协议 */
    static String sanitizeContentHtml(String html) {
        if (html == null || html.isEmpty()) {
            return html;
        }
        String cleaned = DANGEROUS_TAGS.matcher(html).replaceAll("");
        cleaned = EVENT_ATTRS.matcher(cleaned).replaceAll("");
        cleaned = JS_PROTOCOL.matcher(cleaned).replaceAll("$1=\"#\"");
        return cleaned;
    }

    @Override
    public void addCourse(CourseInfo course) {
        if (course.getTitle() == null || course.getTitle().isEmpty()) {
            throw new BizException("课程标题不能为空");
        }
        course.setContent(sanitizeContentHtml(course.getContent()));
        if (course.getStatus() == null) {
            course.setStatus(1);
        }
        if (course.getPointsReward() == null) {
            course.setPointsReward(5);
        }
        if (course.getDuration() == null) {
            course.setDuration(0);
        }
        courseInfoMapper.insert(course);
        // 后台预生成朗读音频，学员打开课程即可秒播
        pregenTtsAsync(course.getId());
    }

    @Override
    public void updateCourse(CourseInfo course) {
        if (course.getId() == null) {
            throw new BizException("课程ID不能为空");
        }
        if (courseInfoMapper.selectById(course.getId()) == null) {
            throw new BizException("课程不存在");
        }
        if (course.getContent() != null) {
            course.setContent(sanitizeContentHtml(course.getContent()));
        }
        // 只更新请求里带上的字段：
        // 编辑表单提交时一定带标题，此时允许把封面、视频、地区清空为 NULL；
        // 列表页上下架等局部更新只传 id 与 status，不能把其他字段误清空。
        boolean fullEdit = course.getTitle() != null;
        LambdaUpdateWrapper<CourseInfo> update = new LambdaUpdateWrapper<>();
        update.eq(CourseInfo::getId, course.getId())
                .set(course.getCategoryId() != null, CourseInfo::getCategoryId, course.getCategoryId())
                .set(course.getTitle() != null, CourseInfo::getTitle, course.getTitle())
                .set(course.getContent() != null, CourseInfo::getContent, course.getContent())
                .set(course.getIntro() != null, CourseInfo::getIntro, course.getIntro())
                .set(course.getDuration() != null, CourseInfo::getDuration, course.getDuration())
                .set(course.getPointsReward() != null, CourseInfo::getPointsReward, course.getPointsReward())
                .set(course.getStatus() != null, CourseInfo::getStatus, course.getStatus())
                .set(CourseInfo::getUpdateTime, LocalDateTime.now());
        if (fullEdit) {
            update.set(CourseInfo::getCover, course.getCover())
                    .set(CourseInfo::getVideoUrl, course.getVideoUrl())
                    .set(CourseInfo::getProvince, course.getProvince())
                    .set(CourseInfo::getCity, course.getCity())
                    .set(CourseInfo::getDistrict, course.getDistrict());
        }
        courseInfoMapper.update(null, update);
        // 内容可能变化：重新预生成朗读音频（未变化时缓存命中，开销极小）
        pregenTtsAsync(course.getId());
    }

    @Override
    @Transactional
    public void deleteCourse(Long id) {
        if (courseInfoMapper.selectById(id) == null) {
            throw new BizException("课程不存在");
        }
        // 删除课程时一并清除该课程的学习记录、行为日志、收藏记录与互动选择题
        studyLogMapper.delete(new QueryWrapper<StudyLog>().eq("course_id", id));
        studyRecordMapper.delete(new QueryWrapper<StudyRecord>().eq("course_id", id));
        favoriteService.removeByCourseId(id);
        courseQuizService.deleteByCourseId(id);
        courseInfoMapper.deleteById(id);
    }

    @Override
    public Map<String, Object> detail(Long id) {
        CourseInfo course = courseInfoMapper.selectById(id);
        if (course == null) {
            throw new BizException("课程不存在");
        }
        fillCategoryName(course);
        Map<String, Object> map = new HashMap<>();
        // 附带当前用户学习进度与收藏状态（未登录返回 null/false）
        Long userId = SecurityUtil.getCurrentUserId();
        course.setFavorite(userId != null && favoriteService.isFavorite(userId, id));
        Integer progress = null;
        if (userId != null) {
            StudyRecord record = studyRecordMapper.selectOne(
                    new QueryWrapper<StudyRecord>().eq("user_id", userId).eq("course_id", id));
            if (record != null) {
                progress = record.getProgress();
            }
        }
        map.put("course", course);
        map.put("progress", progress);
        return map;
    }

    /** 填充课程分类名称 */
    private void fillCategoryName(CourseInfo course) {
        if (course.getCategoryId() != null) {
            CourseCategory category = courseCategoryMapper.selectById(course.getCategoryId());
            if (category != null) {
                course.setCategoryName(category.getCategoryName());
            }
        }
    }
}
