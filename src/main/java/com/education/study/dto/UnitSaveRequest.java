package com.education.study.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 单元新增/编辑请求。
 *
 * @param subject         学科
 * @param textbookVersion 教材版本
 * @param semester        学期
 * @param unitNo          单元序号
 * @param title           单元标题
 * @param isCurrent       是否当前学习单元
 * @param sortOrder       排序值，可空，默认取单元序号
 * @param status          状态：1-启用，0-停用，可空默认启用
 */
public record UnitSaveRequest(

        @NotBlank(message = "请输入学科")
        @Size(max = 32, message = "学科长度不能超过32个字符")
        String subject,

        @NotBlank(message = "请输入教材版本")
        @Size(max = 64, message = "教材版本长度不能超过64个字符")
        String textbookVersion,

        @NotBlank(message = "请输入学期")
        @Size(max = 32, message = "学期长度不能超过32个字符")
        String semester,

        @NotNull(message = "请输入单元序号")
        @Min(value = 1, message = "单元序号必须大于0")
        Integer unitNo,

        @NotBlank(message = "请输入单元标题")
        @Size(max = 128, message = "单元标题长度不能超过128个字符")
        String title,

        @NotNull(message = "请选择是否当前学习单元")
        Boolean isCurrent,

        Integer sortOrder,

        Integer status
) {
}
