package com.elderly.controller;

import com.elderly.common.Result;
import com.elderly.entity.CourseCategory;
import com.elderly.service.CourseService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 课程分类管理（写操作需 ADMIN 或 COURSE_MANAGER）
 */
@RestController
@RequestMapping("/api/category")
@RequiredArgsConstructor
public class CategoryController {

    private final CourseService courseService;

    /** 分类列表：默认返回分类树，flat=true 时返回含子类的扁平列表（管理端选择/展示用） */
    @GetMapping("/list")
    public Result<List<CourseCategory>> list(@RequestParam(required = false) Boolean flat) {
        if (Boolean.TRUE.equals(flat)) {
            return Result.success(courseService.listAllCategories());
        }
        return Result.success(courseService.listCategoryTree());
    }

    /** 新增分类 */
    @PostMapping("/add")
    @PreAuthorize("hasAnyRole('ADMIN','COURSE_MANAGER')")
    public Result<Void> add(@RequestBody CourseCategory category) {
        courseService.addCategory(category);
        return Result.success();
    }

    /** 修改分类 */
    @PutMapping("/update")
    @PreAuthorize("hasAnyRole('ADMIN','COURSE_MANAGER')")
    public Result<Void> update(@RequestBody CourseCategory category) {
        courseService.updateCategory(category);
        return Result.success();
    }

    /** 删除分类 */
    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','COURSE_MANAGER')")
    public Result<Void> delete(@PathVariable Long id) {
        courseService.deleteCategory(id);
        return Result.success();
    }

    /**
     * 一键自动分类：基于课程标题/简介关键词匹配，将课程归入对应分类。
     * 需先执行 init_categories.sql 预置分类，否则无法匹配。
     */
    @PostMapping("/auto-categorize")
    @PreAuthorize("hasAnyRole('ADMIN','COURSE_MANAGER')")
    public Result<java.util.Map<String, Integer>> autoCategorize() {
        return Result.success(courseService.autoCategorize());
    }
}
