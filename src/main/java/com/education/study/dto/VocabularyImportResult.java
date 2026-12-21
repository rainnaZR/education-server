package com.education.study.dto;

import java.util.List;

/**
 * 单词批量导入结果。
 *
 * @param successCount 成功导入条数
 * @param failedCount  失败条数
 * @param errors       失败明细（存在失败时整批不导入）
 */
public record VocabularyImportResult(int successCount, int failedCount, List<ImportError> errors) {
}
