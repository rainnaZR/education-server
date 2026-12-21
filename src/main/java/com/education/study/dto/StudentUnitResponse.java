package com.education.study.dto;

/**
 * 学生端单元响应，包含单词学习进度统计。
 *
 * @param id              单元ID
 * @param subject         学科
 * @param textbookVersion 教材版本
 * @param semester        学期
 * @param unitNo          单元序号
 * @param title           单元标题
 * @param isCurrent       是否当前学习单元
 * @param vocabularyCount 单词总数
 * @param studiedCount    已学习单词数（掌握度 >= 1）
 * @param masteredCount   已掌握单词数（掌握度 >= 2，会拼及以上）
 */
public record StudentUnitResponse(
        Long id,
        String subject,
        String textbookVersion,
        String semester,
        Integer unitNo,
        String title,
        Boolean isCurrent,
        long vocabularyCount,
        long studiedCount,
        long masteredCount
) {
}
