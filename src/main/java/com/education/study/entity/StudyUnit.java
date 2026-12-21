package com.education.study.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 学习单元实体，对应 study_unit 表。
 */
@Data
@TableName("study_unit")
public class StudyUnit {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String subject;

    private String textbookVersion;

    private String semester;

    private Integer unitNo;

    private String title;

    /**
     * 是否当前学习单元：1-是，0-否。
     */
    private Integer isCurrent;

    private Integer sortOrder;

    /**
     * 状态：1-启用，0-停用。
     */
    private Integer status;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
