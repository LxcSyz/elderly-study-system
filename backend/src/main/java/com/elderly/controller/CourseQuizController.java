package com.elderly.controller;

import com.elderly.common.Result;
import com.elderly.entity.CourseQuiz;
import com.elderly.service.impl.CourseQuizService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 课程课后互动选择题接口
 */
@RestController
@RequestMapping("/api/course")
@RequiredArgsConstructor
public class CourseQuizController {

    private final CourseQuizService courseQuizService;

    /** 获取指定课程的课后互动选择题（学员与管理员均可查询） */
    @GetMapping("/{courseId}/quizzes")
    public Result<List<CourseQuiz>> list(@PathVariable Long courseId) {
        return Result.success(courseQuizService.listByCourseId(courseId));
    }

    /** 新增互动选择题（仅管理员 / 课程管理员） */
    @PostMapping("/quiz")
    @PreAuthorize("hasAnyRole('ADMIN', 'COURSE_MANAGER')")
    public Result<CourseQuiz> add(@RequestBody CourseQuiz quiz) {
        return Result.success(courseQuizService.add(quiz));
    }

    /** 修改互动选择题（仅管理员 / 课程管理员） */
    @PutMapping("/quiz/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COURSE_MANAGER')")
    public Result<CourseQuiz> update(@PathVariable Long id, @RequestBody CourseQuiz quiz) {
        return Result.success(courseQuizService.update(id, quiz));
    }

    /** 删除互动选择题（仅管理员 / 课程管理员） */
    @DeleteMapping("/quiz/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'COURSE_MANAGER')")
    public Result<Void> delete(@PathVariable Long id) {
        courseQuizService.delete(id);
        return Result.success();
    }
}
