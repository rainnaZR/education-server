package com.education.study.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 单词新增/编辑请求。
 *
 * @param unitId        所属单元ID
 * @param word          单词或短语
 * @param phonetic      音标，可空
 * @param partOfSpeech  词性，可空
 * @param meaning       释义
 * @param example       例句，可空
 * @param collocation   固定搭配，可空
 * @param difficulty    难度：BASIC-基础，IMPROVE-提高，TRICKY-易错，可空默认 BASIC
 * @param audioUrl      发音音频地址，可空
 * @param sortOrder     排序值，可空默认 0
 */
public record VocabularySaveRequest(

        @NotNull(message = "请选择所属单元")
        Long unitId,

        @NotBlank(message = "请输入单词")
        @Size(max = 128, message = "单词长度不能超过128个字符")
        String word,

        @Size(max = 128, message = "音标长度不能超过128个字符")
        String phonetic,

        @Size(max = 32, message = "词性长度不能超过32个字符")
        String partOfSpeech,

        @NotBlank(message = "请输入释义")
        @Size(max = 500, message = "释义长度不能超过500个字符")
        String meaning,

        @Size(max = 1000, message = "例句长度不能超过1000个字符")
        String example,

        @Size(max = 500, message = "固定搭配长度不能超过500个字符")
        String collocation,

        @Size(max = 16, message = "难度长度不能超过16个字符")
        String difficulty,

        @Size(max = 500, message = "音频地址长度不能超过500个字符")
        String audioUrl,

        Integer sortOrder
) {
}
