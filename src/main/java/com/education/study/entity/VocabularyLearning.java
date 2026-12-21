package com.education.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学生单词学习记录实体，对应 vocabulary_learning 表。
 */
@Data
@TableName("vocabulary_learning")
public class VocabularyLearning {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long studentId;

    private Long vocabularyId;

    /**
     * 掌握度：0-未学，1-认识，2-会拼，3-会用。
     */
    private Integer mastery;

    /**
     * 最近一次记忆卡自评：KNOWN-认识，FUZZY-模糊，UNKNOWN-不认识。
     */
    private String cardStatus;

    private Integer dictationCorrectCount;

    private Integer dictationWrongCount;

    private LocalDateTime lastStudyAt;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
