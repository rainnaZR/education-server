package com.education.study.dto;

import com.education.study.entity.StudyUnit;

/**
 * 管理端单元响应。
 *
 * @param id              单元ID
 * @param subject         学科
 * @param textbookVersion 教材版本
 * @param semester        学期
 * @param unitNo          单元序号
 * @param title           单元标题
 * @param isCurrent       是否当前学习单元
 * @param sortOrder       排序值
 * @param status          状态：1-启用，0-停用
 * @param vocabularyCount 单元下单词数量
 */
public record UnitResponse(
        Long id,
        String subject,
        String textbookVersion,
        String semester,
        Integer unitNo,
        String title,
        Boolean isCurrent,
        Integer sortOrder,
        Integer status,
        long vocabularyCount
) {

    /**
     * 由单元实体与单词数量构造响应。
     *
     * @param unit            单元实体
     * @param vocabularyCount 单词数量
     * @return 管理端单元响应
     */
    public static UnitResponse from(StudyUnit unit, long vocabularyCount) {
        return new UnitResponse(
                unit.getId(),
                unit.getSubject(),
                unit.getTextbookVersion(),
                unit.getSemester(),
                unit.getUnitNo(),
                unit.getTitle(),
                Integer.valueOf(1).equals(unit.getIsCurrent()),
                unit.getSortOrder(),
                unit.getStatus(),
                vocabularyCount);
    }
}
