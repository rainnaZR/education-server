package com.education.study.service;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.education.common.BusinessException;
import com.education.common.ErrorCode;
import com.education.study.dto.CardStudyRequest;
import com.education.study.dto.DictationResultResponse;
import com.education.study.dto.DictationSubmitRequest;
import com.education.study.dto.LearningStateResponse;
import com.education.study.dto.StudentVocabularyResponse;
import com.education.study.entity.Vocabulary;
import com.education.study.entity.VocabularyLearning;
import com.education.study.mapper.VocabularyLearningMapper;
import com.education.study.mapper.VocabularyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 学生单词学习业务服务：单元单词学习状态查询、记忆卡自评、听音写词判分。
 */
@Service
@RequiredArgsConstructor
public class VocabularyLearningService {

    private static final String CARD_KNOWN = "KNOWN";
    private static final String CARD_FUZZY = "FUZZY";
    private static final String CARD_UNKNOWN = "UNKNOWN";
    private static final Set<String> CARD_STATUSES = Set.of(CARD_KNOWN, CARD_FUZZY, CARD_UNKNOWN);
    private static final int MASTERY_RECOGNIZE = 1;
    private static final int MASTERY_SPELL = 2;

    private final VocabularyMapper vocabularyMapper;
    private final VocabularyLearningMapper vocabularyLearningMapper;
    private final StudyUnitService studyUnitService;

    /**
     * 查询指定单元下全部单词及当前学生的掌握状态，按排序值与 ID 升序。
     *
     * @param studentId 学生用户 ID
     * @param unitId    单元 ID
     * @return 带学习记录的单词列表
     */
    public List<StudentVocabularyResponse> listByUnit(Long studentId, Long unitId) {
        studyUnitService.getRequiredUnit(unitId);
        List<Vocabulary> vocabularies = vocabularyMapper.selectList(
                Wrappers.<Vocabulary>lambdaQuery()
                        .eq(Vocabulary::getUnitId, unitId)
                        .orderByAsc(Vocabulary::getSortOrder, Vocabulary::getId));
        if (vocabularies.isEmpty()) {
            return List.of();
        }
        List<Long> vocabularyIds = vocabularies.stream().map(Vocabulary::getId).toList();
        Map<Long, VocabularyLearning> learningByVocab = vocabularyLearningMapper.selectList(
                        Wrappers.<VocabularyLearning>lambdaQuery()
                                .eq(VocabularyLearning::getStudentId, studentId)
                                .in(VocabularyLearning::getVocabularyId, vocabularyIds))
                .stream()
                .collect(Collectors.toMap(VocabularyLearning::getVocabularyId, Function.identity(), (a, b) -> a));
        return vocabularies.stream()
                .map(vocabulary -> StudentVocabularyResponse.from(vocabulary, learningByVocab.get(vocabulary.getId())))
                .toList();
    }

    /**
     * 提交单词记忆卡自评：记录最近自评状态与学习时间。
     * 自评为 KNOWN 时掌握度至少提升到 1（认识）；FUZZY / UNKNOWN 不降低已有掌握度。
     *
     * @param studentId      学生用户 ID
     * @param vocabularyId   单词 ID
     * @param request        自评参数
     * @return 更新后的学习状态
     */
    @Transactional(rollbackFor = Exception.class)
    public LearningStateResponse submitCard(Long studentId, Long vocabularyId, CardStudyRequest request) {
        String cardStatus = request.cardStatus().trim().toUpperCase();
        if (!CARD_STATUSES.contains(cardStatus)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "自评结果只能是 KNOWN、FUZZY 或 UNKNOWN");
        }
        requireVocabulary(vocabularyId);
        VocabularyLearning learning = getOrCreateLearning(studentId, vocabularyId);
        learning.setCardStatus(cardStatus);
        if (CARD_KNOWN.equals(cardStatus)) {
            learning.setMastery(Math.max(safeMastery(learning), MASTERY_RECOGNIZE));
        }
        learning.setLastStudyAt(LocalDateTime.now());
        saveLearning(learning);
        return LearningStateResponse.from(learning);
    }

    /**
     * 提交听音写词答案：忽略大小写与首尾空格比对单词拼写，并累计听写正确/错误次数。
     * 拼写正确时掌握度至少提升到 2（会拼）；拼写错误不降低已有掌握度。
     *
     * @param studentId    学生用户 ID
     * @param vocabularyId 单词 ID
     * @param request      拼写答案
     * @return 判分结果与更新后的学习状态
     */
    @Transactional(rollbackFor = Exception.class)
    public DictationResultResponse submitDictation(Long studentId, Long vocabularyId, DictationSubmitRequest request) {
        Vocabulary vocabulary = requireVocabulary(vocabularyId);
        VocabularyLearning learning = getOrCreateLearning(studentId, vocabularyId);
        boolean correct = request.answer().trim().equalsIgnoreCase(vocabulary.getWord().trim());
        if (correct) {
            learning.setDictationCorrectCount(safeCount(learning.getDictationCorrectCount()) + 1);
            learning.setMastery(Math.max(safeMastery(learning), MASTERY_SPELL));
        } else {
            learning.setDictationWrongCount(safeCount(learning.getDictationWrongCount()) + 1);
        }
        learning.setLastStudyAt(LocalDateTime.now());
        saveLearning(learning);
        return new DictationResultResponse(
                correct,
                vocabulary.getWord(),
                learning.getMastery(),
                learning.getDictationCorrectCount(),
                learning.getDictationWrongCount());
    }

    /**
     * 查询单词并校验存在。
     *
     * @param vocabularyId 单词 ID
     * @return 单词实体
     */
    private Vocabulary requireVocabulary(Long vocabularyId) {
        Vocabulary vocabulary = vocabularyId == null ? null : vocabularyMapper.selectById(vocabularyId);
        if (vocabulary == null) {
            throw new BusinessException(ErrorCode.VOCABULARY_NOT_FOUND);
        }
        return vocabulary;
    }

    /**
     * 查询学生对指定单词的学习记录，不存在时构造一条初始记录（未落库）。
     *
     * @param studentId    学生用户 ID
     * @param vocabularyId 单词 ID
     * @return 学习记录
     */
    private VocabularyLearning getOrCreateLearning(Long studentId, Long vocabularyId) {
        VocabularyLearning learning = vocabularyLearningMapper.selectOne(
                Wrappers.<VocabularyLearning>lambdaQuery()
                        .eq(VocabularyLearning::getStudentId, studentId)
                        .eq(VocabularyLearning::getVocabularyId, vocabularyId));
        if (learning != null) {
            return learning;
        }
        VocabularyLearning created = new VocabularyLearning();
        created.setStudentId(studentId);
        created.setVocabularyId(vocabularyId);
        created.setMastery(0);
        created.setDictationCorrectCount(0);
        created.setDictationWrongCount(0);
        return created;
    }

    /**
     * 新增或更新学习记录。
     *
     * @param learning 学习记录
     */
    private void saveLearning(VocabularyLearning learning) {
        if (learning.getId() == null) {
            vocabularyLearningMapper.insert(learning);
        } else {
            vocabularyLearningMapper.updateById(learning);
        }
    }

    /**
     * 安全读取掌握度，空值按 0 处理。
     *
     * @param learning 学习记录
     * @return 掌握度
     */
    private int safeMastery(VocabularyLearning learning) {
        return learning.getMastery() == null ? 0 : learning.getMastery();
    }

    /**
     * 安全读取计数，空值按 0 处理。
     *
     * @param count 计数值
     * @return 计数
     */
    private int safeCount(Integer count) {
        return count == null ? 0 : count;
    }
}
