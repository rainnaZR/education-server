package com.education.study.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.education.study.entity.VocabularyLearning;
import org.apache.ibatis.annotations.Mapper;

/**
 * 学生单词学习记录 Mapper。
 */
@Mapper
public interface VocabularyLearningMapper extends BaseMapper<VocabularyLearning> {
}
