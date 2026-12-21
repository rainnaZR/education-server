package com.education.study.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.education.common.BusinessException;
import com.education.common.ErrorCode;
import com.education.common.PageResponse;
import com.education.study.dto.StudentUnitResponse;
import com.education.study.dto.UnitResponse;
import com.education.study.dto.UnitSaveRequest;
import com.education.study.entity.StudyUnit;
import com.education.study.entity.Vocabulary;
import com.education.study.entity.VocabularyLearning;
import com.education.study.mapper.StudyUnitMapper;
import com.education.study.mapper.VocabularyLearningMapper;
import com.education.study.mapper.VocabularyMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 学习单元业务服务：管理端分页与增删改、学生端单元列表及进度统计。
 */
@Service
@RequiredArgsConstructor
public class StudyUnitService {

    private static final int STATUS_ENABLED = 1;
    private static final int STATUS_DISABLED = 0;
    private static final int IS_CURRENT = 1;
    private static final int NOT_CURRENT = 0;
    private static final long MAX_PAGE_SIZE = 100;

    private final StudyUnitMapper studyUnitMapper;
    private final VocabularyMapper vocabularyMapper;
    private final VocabularyLearningMapper vocabularyLearningMapper;

    /**
     * 分页查询单元，支持按学科、学期筛选和标题关键字模糊查询。
     * 页码小于 1 时按 1 处理，每页条数限制在 1~100。
     *
     * @param page     页码
     * @param pageSize 每页条数
     * @param subject  学科，可空
     * @param semester 学期，可空
     * @param keyword  标题关键字，可空
     * @return 分页单元列表
     */
    public PageResponse<UnitResponse> listPage(long page, long pageSize, String subject,
                                               String semester, String keyword) {
        long currentPage = Math.max(page, 1);
        long size = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);

        LambdaQueryWrapper<StudyUnit> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(StringUtils.hasText(subject), StudyUnit::getSubject, subject == null ? null : subject.trim());
        wrapper.eq(StringUtils.hasText(semester), StudyUnit::getSemester, semester == null ? null : semester.trim());
        wrapper.like(StringUtils.hasText(keyword), StudyUnit::getTitle, keyword == null ? null : keyword.trim());
        wrapper.orderByAsc(StudyUnit::getSortOrder, StudyUnit::getUnitNo, StudyUnit::getId);

        long total = studyUnitMapper.selectCount(wrapper);
        long offset = (currentPage - 1) * size;
        List<StudyUnit> units = studyUnitMapper.selectList(wrapper.last("LIMIT " + offset + ", " + size));
        List<UnitResponse> list = units.stream()
                .map(unit -> UnitResponse.from(unit, countVocabulary(unit.getId())))
                .toList();
        return new PageResponse<>(list, total, currentPage, size);
    }

    /**
     * 查询学生端可见的启用单元列表，支持按学科筛选，并统计每个单元的单词总数、已学数与已掌握数。
     * 已学：掌握度 >= 1（认识及以上）；已掌握：掌握度 >= 2（会拼及以上）。
     *
     * @param studentId 当前登录学生 ID
     * @param subject   学科，可空；为空时返回全部启用单元
     * @return 按排序值、单元序号升序的单元列表
     */
    public List<StudentUnitResponse> listForStudent(Long studentId, String subject) {
        List<StudyUnit> units = studyUnitMapper.selectList(
                Wrappers.<StudyUnit>lambdaQuery()
                        .eq(StudyUnit::getStatus, STATUS_ENABLED)
                        .eq(StringUtils.hasText(subject), StudyUnit::getSubject,
                                subject == null ? null : subject.trim())
                        .orderByAsc(StudyUnit::getSortOrder, StudyUnit::getUnitNo, StudyUnit::getId));
        if (units.isEmpty()) {
            return List.of();
        }

        Map<Long, List<Vocabulary>> vocabByUnit = vocabularyMapper.selectList(
                        Wrappers.<Vocabulary>lambdaQuery().orderByAsc(Vocabulary::getId))
                .stream()
                .collect(Collectors.groupingBy(Vocabulary::getUnitId));
        Map<Long, VocabularyLearning> learningByVocab = vocabularyLearningMapper.selectList(
                        Wrappers.<VocabularyLearning>lambdaQuery().eq(VocabularyLearning::getStudentId, studentId))
                .stream()
                .collect(Collectors.toMap(VocabularyLearning::getVocabularyId, Function.identity(), (a, b) -> a));

        return units.stream().map(unit -> {
            List<Vocabulary> vocabularies = vocabByUnit.getOrDefault(unit.getId(), List.of());
            long studied = 0;
            long mastered = 0;
            for (Vocabulary vocabulary : vocabularies) {
                VocabularyLearning learning = learningByVocab.get(vocabulary.getId());
                int mastery = learning == null || learning.getMastery() == null ? 0 : learning.getMastery();
                if (mastery >= 1) {
                    studied++;
                }
                if (mastery >= 2) {
                    mastered++;
                }
            }
            return new StudentUnitResponse(
                    unit.getId(),
                    unit.getSubject(),
                    unit.getTextbookVersion(),
                    unit.getSemester(),
                    unit.getUnitNo(),
                    unit.getTitle(),
                    Integer.valueOf(1).equals(unit.getIsCurrent()),
                    vocabularies.size(),
                    studied,
                    mastered);
        }).toList();
    }

    /**
     * 新增单元：校验同一学科/教材版本/学期下单元序号唯一；若设为当前单元则取消同范围其他单元的当前标记。
     *
     * @param request 单元参数
     * @return 新建的单元响应
     */
    public UnitResponse create(UnitSaveRequest request) {
        String subject = request.subject().trim();
        String textbookVersion = request.textbookVersion().trim();
        String semester = request.semester().trim();
        String title = request.title().trim();
        checkUnitNoUnique(subject, textbookVersion, semester, request.unitNo(), null);

        if (Boolean.TRUE.equals(request.isCurrent())) {
            clearCurrentFlag(subject, textbookVersion, semester);
        }

        StudyUnit unit = new StudyUnit();
        unit.setSubject(subject);
        unit.setTextbookVersion(textbookVersion);
        unit.setSemester(semester);
        unit.setUnitNo(request.unitNo());
        unit.setTitle(title);
        unit.setIsCurrent(Boolean.TRUE.equals(request.isCurrent()) ? IS_CURRENT : NOT_CURRENT);
        unit.setSortOrder(request.sortOrder() == null ? request.unitNo() : request.sortOrder());
        unit.setStatus(normalizeStatus(request.status()));
        studyUnitMapper.insert(unit);
        return UnitResponse.from(unit, 0);
    }

    /**
     * 编辑单元：校验单元存在与序号唯一；若设为当前单元则取消同范围其他单元的当前标记。
     *
     * @param id      单元 ID
     * @param request 单元参数
     * @return 更新后的单元响应
     */
    public UnitResponse update(Long id, UnitSaveRequest request) {
        StudyUnit unit = getRequiredUnit(id);
        String subject = request.subject().trim();
        String textbookVersion = request.textbookVersion().trim();
        String semester = request.semester().trim();
        String title = request.title().trim();
        checkUnitNoUnique(subject, textbookVersion, semester, request.unitNo(), id);

        if (Boolean.TRUE.equals(request.isCurrent())) {
            clearCurrentFlag(subject, textbookVersion, semester);
        }

        unit.setSubject(subject);
        unit.setTextbookVersion(textbookVersion);
        unit.setSemester(semester);
        unit.setUnitNo(request.unitNo());
        unit.setTitle(title);
        unit.setIsCurrent(Boolean.TRUE.equals(request.isCurrent()) ? IS_CURRENT : NOT_CURRENT);
        unit.setSortOrder(request.sortOrder() == null ? request.unitNo() : request.sortOrder());
        unit.setStatus(normalizeStatus(request.status()));
        studyUnitMapper.updateById(unit);
        return UnitResponse.from(unit, countVocabulary(id));
    }

    /**
     * 删除单元：存在关联单词时拒绝删除，避免误删单词与学习记录。
     *
     * @param id 单元 ID
     */
    public void delete(Long id) {
        getRequiredUnit(id);
        if (countVocabulary(id) > 0) {
            throw new BusinessException(ErrorCode.UNIT_HAS_VOCABULARIES);
        }
        studyUnitMapper.deleteById(id);
    }

    /**
     * 按 ID 查询单元，不存在时抛出「单元不存在」业务异常。
     *
     * @param id 单元 ID
     * @return 单元实体
     */
    public StudyUnit getRequiredUnit(Long id) {
        StudyUnit unit = id == null ? null : studyUnitMapper.selectById(id);
        if (unit == null) {
            throw new BusinessException(ErrorCode.UNIT_NOT_FOUND);
        }
        return unit;
    }

    /**
     * 统计指定单元下的单词数量。
     *
     * @param unitId 单元 ID
     * @return 单词数量
     */
    public long countVocabulary(Long unitId) {
        return vocabularyMapper.selectCount(
                Wrappers.<Vocabulary>lambdaQuery().eq(Vocabulary::getUnitId, unitId));
    }

    /**
     * 校验同教材版本与学期下单元序号唯一。
     *
     * @param subject         学科
     * @param textbookVersion 教材版本
     * @param semester        学期
     * @param unitNo          单元序号
     * @param excludeId       编辑时排除的当前单元 ID，新增传 null
     */
    private void checkUnitNoUnique(String subject, String textbookVersion, String semester, Integer unitNo, Long excludeId) {
        LambdaQueryWrapper<StudyUnit> wrapper = Wrappers.<StudyUnit>lambdaQuery()
                .eq(StudyUnit::getSubject, subject)
                .eq(StudyUnit::getTextbookVersion, textbookVersion)
                .eq(StudyUnit::getSemester, semester)
                .eq(StudyUnit::getUnitNo, unitNo)
                .ne(excludeId != null, StudyUnit::getId, excludeId);
        if (studyUnitMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ErrorCode.UNIT_NO_DUPLICATE);
        }
    }

    /**
     * 取消同一学科/教材版本/学期下其他单元的当前学习标记。
     *
     * @param subject         学科
     * @param textbookVersion 教材版本
     * @param semester        学期
     */
    private void clearCurrentFlag(String subject, String textbookVersion, String semester) {
        studyUnitMapper.update(null, Wrappers.<StudyUnit>lambdaUpdate()
                .set(StudyUnit::getIsCurrent, NOT_CURRENT)
                .eq(StudyUnit::getIsCurrent, IS_CURRENT)
                .eq(StudyUnit::getSubject, subject)
                .eq(StudyUnit::getTextbookVersion, textbookVersion)
                .eq(StudyUnit::getSemester, semester));
    }

    /**
     * 归一化单元状态，空值默认启用，仅允许 0 或 1。
     *
     * @param status 原始状态
     * @return 归一化后的状态
     */
    private Integer normalizeStatus(Integer status) {
        if (status == null) {
            return STATUS_ENABLED;
        }
        if (status != STATUS_ENABLED && status != STATUS_DISABLED) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "状态只能是 0 或 1");
        }
        return status;
    }
}
