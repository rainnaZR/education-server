package com.education.study.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 单词记忆卡自评请求。
 *
 * @param cardStatus 自评结果：KNOWN-认识，FUZZY-模糊，UNKNOWN-不认识
 */
public record CardStudyRequest(

        @NotBlank(message = "请选择自评结果")
        @Size(max = 16, message = "自评结果不正确")
        String cardStatus
) {
}
