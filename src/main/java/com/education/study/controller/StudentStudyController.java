package com.education.study.controller;

import com.education.common.BusinessException;
import com.education.common.ErrorCode;
import com.education.common.Result;
import com.education.security.LoginUser;
import com.education.study.dto.CardStudyRequest;
import com.education.study.dto.DictationResultResponse;
import com.education.study.dto.DictationSubmitRequest;
import com.education.study.dto.LearningStateResponse;
import com.education.study.dto.StudentUnitResponse;
import com.education.study.dto.StudentVocabularyResponse;
import com.education.study.service.StudyUnitService;
import com.education.study.service.VocabularyLearningService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生端学习接口（仅 STUDENT 角色可访问）：单元列表、单元单词、记忆卡自评与听音写词。
 * 学生身份一律从 JWT 解析出的登录用户获取，不接收前端传入的学生 ID。
 */
@Tag(name = "学生端-单词学习")
@RestController
@RequestMapping("/api/student")
@RequiredArgsConstructor
public class StudentStudyController {

    private final StudyUnitService studyUnitService;
    private final VocabularyLearningService vocabularyLearningService;

    /**
     * 查询当前学生可见的启用单元列表及学习进度统计，支持按学科筛选。
     *
     * @param loginUser 当前登录学生
     * @param subject   学科，可空；为空时返回全部启用单元
     * @return 单元列表
     */
    @Operation(summary = "查询单元列表")
    @GetMapping("/units")
    public Result<List<StudentUnitResponse>> units(
            @Parameter(hidden = true) @AuthenticationPrincipal LoginUser loginUser,
            @RequestParam(required = false) String subject) {
        return Result.success(studyUnitService.listForStudent(requireUserId(loginUser), subject));
    }

    /**
     * 查询指定单元下的单词列表及当前学生的掌握状态。
     *
     * @param loginUser 当前登录学生
     * @param unitId    单元 ID
     * @return 单词列表
     */
    @Operation(summary = "查询单元单词列表")
    @GetMapping("/units/{unitId}/vocabularies")
    public Result<List<StudentVocabularyResponse>> vocabularies(
            @Parameter(hidden = true) @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long unitId) {
        return Result.success(vocabularyLearningService.listByUnit(requireUserId(loginUser), unitId));
    }

    /**
     * 提交单词记忆卡自评。
     *
     * @param loginUser    当前登录学生
     * @param vocabularyId 单词 ID
     * @param request      自评参数
     * @return 更新后的学习状态
     */
    @Operation(summary = "提交记忆卡自评")
    @PostMapping("/vocabularies/{vocabularyId}/card")
    public Result<LearningStateResponse> submitCard(
            @Parameter(hidden = true) @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long vocabularyId,
            @Valid @RequestBody CardStudyRequest request) {
        return Result.success(vocabularyLearningService.submitCard(requireUserId(loginUser), vocabularyId, request));
    }

    /**
     * 提交听音写词拼写并返回判分结果。
     *
     * @param loginUser    当前登录学生
     * @param vocabularyId 单词 ID
     * @param request      拼写答案
     * @return 判分结果
     */
    @Operation(summary = "提交听音写词")
    @PostMapping("/vocabularies/{vocabularyId}/dictation")
    public Result<DictationResultResponse> submitDictation(
            @Parameter(hidden = true) @AuthenticationPrincipal LoginUser loginUser,
            @PathVariable Long vocabularyId,
            @Valid @RequestBody DictationSubmitRequest request) {
        return Result.success(
                vocabularyLearningService.submitDictation(requireUserId(loginUser), vocabularyId, request));
    }

    /**
     * 从登录用户上下文取学生 ID，缺失时按未登录处理。
     *
     * @param loginUser 登录用户
     * @return 用户 ID
     */
    private Long requireUserId(LoginUser loginUser) {
        if (loginUser == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED);
        }
        return loginUser.getId();
    }
}
