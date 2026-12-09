package com.elderly.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 课程课后互动选择题实体（对应 course_quiz）
 */
@Data
@TableName("course_quiz")
public class CourseQuiz {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long courseId;

    private String question;

    private String optionA;

    private String optionB;

    private String optionC;

    private String optionD;

    /** 正确选项：A / B / C / D */
    private String correctOption;

    /** 答案解析（支持语音朗读） */
    private String explanation;

    private Integer sortOrder;

    private LocalDateTime createTime;

    private LocalDateTime updateTime;
}
