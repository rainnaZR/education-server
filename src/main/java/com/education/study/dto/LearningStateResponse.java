package com.education.study.dto;

import com.education.study.entity.VocabularyLearning;

import java.time.LocalDateTime;

/**
 * 单词学习状态响应。
 *
 * @param vocabularyId          单词ID
 * @param mastery               掌握度：0-未学，1-认识，2-会拼，3-会用
 * @param cardStatus            最近一次记忆卡自评
 * @param dictationCorrectCount 听写正确次数
 * @param dictationWrongCount   听写错误次数
 * @param lastStudyAt           最近学习时间
 */
public record LearningStateResponse(
        Long vocabularyId,
        Integer mastery,
        String cardStatus,
        Integer dictationCorrectCount,
        Integer dictationWrongCount,
        LocalDateTime lastStudyAt
) {

    /**
     * 由学习记录构造响应。
     *
     * @param learning 学习记录
     * @return 学习状态响应
     */
    public static LearningStateResponse from(VocabularyLearning learning) {
        return new LearningStateResponse(
                learning.getVocabularyId(),
                learning.getMastery(),
                learning.getCardStatus(),
                learning.getDictationCorrectCount(),
                learning.getDictationWrongCount(),
                learning.getLastStudyAt());
    }
}
