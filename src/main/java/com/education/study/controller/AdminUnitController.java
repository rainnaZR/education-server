package com.education.study.controller;

import com.education.common.PageResponse;
import com.education.common.Result;
import com.education.study.dto.UnitResponse;
import com.education.study.dto.UnitSaveRequest;
import com.education.study.service.StudyUnitService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端单元管理接口（仅 ADMIN 角色可访问）。
 */
@Tag(name = "管理端-单元管理")
@RestController
@RequestMapping("/api/admin/units")
@RequiredArgsConstructor
public class AdminUnitController {

    private final StudyUnitService studyUnitService;

    /**
     * 分页查询单元列表，支持学科、学期筛选与标题关键字搜索。
     *
     * @param page     页码，默认 1
     * @param pageSize 每页条数，默认 10
     * @param subject  学科，可空
     * @param semester 学期，可空
     * @param keyword  标题关键字，可空
     * @return 分页单元列表
     */
    @Operation(summary = "分页查询单元")
    @GetMapping
    public Result<PageResponse<UnitResponse>> page(
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize,
            @RequestParam(required = false) String subject,
            @RequestParam(required = false) String semester,
            @RequestParam(required = false) String keyword) {
        return Result.success(studyUnitService.listPage(page, pageSize, subject, semester, keyword));
    }

    /**
     * 新增单元。
     *
     * @param request 单元参数
     * @return 新建的单元
     */
    @Operation(summary = "新增单元")
    @PostMapping
    public Result<UnitResponse> create(@Valid @RequestBody UnitSaveRequest request) {
        return Result.success(studyUnitService.create(request));
    }

    /**
     * 编辑单元。
     *
     * @param id      单元 ID
     * @param request 单元参数
     * @return 更新后的单元
     */
    @Operation(summary = "编辑单元")
    @PutMapping("/{id}")
    public Result<UnitResponse> update(@PathVariable Long id, @Valid @RequestBody UnitSaveRequest request) {
        return Result.success(studyUnitService.update(id, request));
    }

    /**
     * 删除单元（存在关联单词时不允许删除）。
     *
     * @param id 单元 ID
     * @return 成功响应
     */
    @Operation(summary = "删除单元")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        studyUnitService.delete(id);
        return Result.success();
    }
}
