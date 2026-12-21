package com.education.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 单词实体，对应 vocabulary 表。
 */
@Data
@TableName("vocabulary")
public class Vocabulary {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long unitId;

    private String word;

    private String phonetic;

    private String partOfSpeech;

    private String meaning;

    private String example;

    private String collocation;

    /**
     * 难度：BASIC-基础，IMPROVE-提高，TRICKY-易错。
     */
    private String difficulty;

    private String audioUrl;

    private Integer sortOrder;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
