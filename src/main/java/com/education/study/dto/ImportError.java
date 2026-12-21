package com.education.study.dto;

/**
 * 单词导入单行错误。
 *
 * @param row     Excel 行号（从 1 开始，含表头）
 * @param message 错误原因
 */
public record ImportError(int row, String message) {
}
