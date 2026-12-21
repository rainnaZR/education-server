package com.education.study.dto;

import com.education.study.entity.Vocabulary;

/**
 * 管理端单词响应。
 *
 * @param id           单词ID
 * @param unitId       所属单元ID
 * @param word         单词或短语
 * @param phonetic     音标
 * @param partOfSpeech 词性
 * @param meaning      释义
 * @param example      例句
 * @param collocation  固定搭配
 * @param difficulty   难度
 * @param audioUrl     发音音频地址
 * @param sortOrder    排序值
 */
public record VocabularyResponse(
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
        Integer sortOrder
) {

    /**
     * 由单词实体构造管理端响应。
     *
     * @param vocabulary 单词实体
     * @return 管理端单词响应
     */
    public static VocabularyResponse from(Vocabulary vocabulary) {
        return new VocabularyResponse(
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
                vocabulary.getSortOrder());
    }
}
