package com.elderly.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.elderly.common.BizException;
import com.elderly.entity.CourseQuiz;
import com.elderly.mapper.CourseInfoMapper;
import com.elderly.mapper.CourseQuizMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * 课程课后互动选择题服务
 */
@Service
@RequiredArgsConstructor
public class CourseQuizService {

    private final CourseQuizMapper courseQuizMapper;
    private final CourseInfoMapper courseInfoMapper;

    public List<CourseQuiz> listByCourseId(Long courseId) {
        if (courseId == null) {
            return List.of();
        }
        return courseQuizMapper.selectList(new QueryWrapper<CourseQuiz>()
                .eq("course_id", courseId)
                .orderByAsc("sort_order", "id"));
    }

    public CourseQuiz add(CourseQuiz quiz) {
        validateAndNormalize(quiz);
        if (courseInfoMapper.selectById(quiz.getCourseId()) == null) {
            throw new BizException("关联课程不存在");
        }
        quiz.setId(null);
        LocalDateTime now = LocalDateTime.now();
        quiz.setCreateTime(now);
        quiz.setUpdateTime(now);
        courseQuizMapper.insert(quiz);
        return quiz;
    }

    public CourseQuiz update(Long id, CourseQuiz quiz) {
        if (id == null) {
            throw new BizException("题目ID不能为空");
        }
        CourseQuiz existing = courseQuizMapper.selectById(id);
        if (existing == null) {
            throw new BizException("选择题不存在");
        }
        if (quiz.getCourseId() == null) {
            quiz.setCourseId(existing.getCourseId());
        }
        validateAndNormalize(quiz);
        quiz.setId(id);
        quiz.setCreateTime(existing.getCreateTime());
        quiz.setUpdateTime(LocalDateTime.now());
        courseQuizMapper.updateById(quiz);
        return quiz;
    }

    public void delete(Long id) {
        if (id == null || courseQuizMapper.selectById(id) == null) {
            throw new BizException("选择题不存在");
        }
        courseQuizMapper.deleteById(id);
    }

    public void deleteByCourseId(Long courseId) {
        if (courseId == null) {
            return;
        }
        courseQuizMapper.delete(new QueryWrapper<CourseQuiz>().eq("course_id", courseId));
    }

    private void validateAndNormalize(CourseQuiz quiz) {
        if (quiz == null) {
            throw new BizException("题目内容不能为空");
        }
        if (quiz.getCourseId() == null) {
            throw new BizException("课程ID不能为空");
        }
        String q = trimToNull(quiz.getQuestion());
        String a = trimToNull(quiz.getOptionA());
        String b = trimToNull(quiz.getOptionB());
        String c = trimToNull(quiz.getOptionC());
        String d = trimToNull(quiz.getOptionD());
        if (q == null) {
            throw new BizException("题目题干不能为空");
        }
        if (a == null || b == null) {
            throw new BizException("选项 A 和选项 B 不能为空");
        }
        String correct = quiz.getCorrectOption() == null ? "" : quiz.getCorrectOption().trim().toUpperCase(Locale.ROOT);
        if (!List.of("A", "B", "C", "D").contains(correct)) {
            throw new BizException("正确选项必须为 A、B、C 或 D");
        }
        if ("C".equals(correct) && c == null) {
            throw new BizException("正确选项为 C 时，选项 C 不能为空");
        }
        if ("D".equals(correct) && d == null) {
            throw new BizException("正确选项为 D 时，选项 D 不能为空");
        }
        quiz.setQuestion(q);
        quiz.setOptionA(a);
        quiz.setOptionB(b);
        quiz.setOptionC(c);
        quiz.setOptionD(d);
        quiz.setCorrectOption(correct);
        quiz.setExplanation(trimToNull(quiz.getExplanation()));
        if (quiz.getSortOrder() == null || quiz.getSortOrder() < 1) {
            quiz.setSortOrder(1);
        }
    }

    private static String trimToNull(String s) {
        if (s == null) {
            return null;
        }
        String trimmed = s.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
