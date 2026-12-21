package com.education.study.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 听音写词提交请求。
 *
 * @param answer 学生输入的拼写
 */
public record DictationSubmitRequest(

        @NotBlank(message = "请输入拼写")
        @Size(max = 128, message = "拼写长度不能超过128个字符")
        String answer
) {
}
