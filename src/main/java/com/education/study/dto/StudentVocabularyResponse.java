package com.education.study.dto;

import com.education.study.entity.Vocabulary;
import com.education.study.entity.VocabularyLearning;

import java.time.LocalDateTime;

/**
 * 学生端单词响应，包含当前学生的掌握度与学习记录。
 *
 * @param id                    单词ID
 * @param unitId                所属单元ID
 * @param word                  单词或短语
 * @param phonetic              音标
 * @param partOfSpeech          词性
 * @param meaning               释义
 * @param example               例句
 * @param collocation           固定搭配
 * @param difficulty            难度
 * @param audioUrl              发音音频地址
 * @param mastery               掌握度：0-未学，1-认识，2-会拼，3-会用
 * @param cardStatus            最近一次记忆卡自评
 * @param dictationCorrectCount 听写正确次数
 * @param dictationWrongCount   听写错误次数
 * @param lastStudyAt           最近学习时间
 */
public record StudentVocabularyResponse(
        Long id,
        Long unitId,
        String word,
        String phonetic,
        String partOfSpeech,
        String meaning,
        String example,
        String collocation,
        String difficulty,
        String audioUrl,
        Integer mastery,
        String cardStatus,
        Integer dictationCorrectCount,
        Integer dictationWrongCount,
        LocalDateTime lastStudyAt
) {

    /**
     * 由单词与学习记录构造学生端响应；学习记录为空时按未学状态返回。
     *
     * @param vocabulary 单词实体
     * @param learning   学习记录，可为 null
     * @return 学生端单词响应
     */
    public static StudentVocabularyResponse from(Vocabulary vocabulary, VocabularyLearning learning) {
        return new StudentVocabularyResponse(
                vocabulary.getId(),
                vocabulary.getUnitId(),
                vocabulary.getWord(),
                vocabulary.getPhonetic(),
                vocabulary.getPartOfSpeech(),
                vocabulary.getMeaning(),
                vocabulary.getExample(),
                vocabulary.getCollocation(),
                vocabulary.getDifficulty(),
                vocabulary.getAudioUrl(),
                learning == null ? 0 : learning.getMastery(),
                learning == null ? null : learning.getCardStatus(),
                learning == null ? 0 : learning.getDictationCorrectCount(),
                learning == null ? 0 : learning.getDictationWrongCount(),
                learning == null ? null : learning.getLastStudyAt());
    }
}
