package com.education.study.dto;

/**
 * 听音写词判分结果响应。
 *
 * @param correct               是否拼写正确
 * @param correctAnswer         正确拼写
 * @param mastery               提交后的掌握度
 * @param dictationCorrectCount 听写正确次数
 * @param dictationWrongCount   听写错误次数
 */
public record DictationResultResponse(
        boolean correct,
        String correctAnswer,
        Integer mastery,
        Integer dictationCorrectCount,
        Integer dictationWrongCount
) {
}
