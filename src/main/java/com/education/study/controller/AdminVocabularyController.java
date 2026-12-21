package com.education.study.controller;

import com.education.common.PageResponse;
import com.education.common.Result;
import com.education.study.dto.VocabularyImportResult;
import com.education.study.dto.VocabularyResponse;
import com.education.study.dto.VocabularySaveRequest;
import com.education.study.service.VocabularyService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;

/**
 * 管理端单词管理接口（仅 ADMIN 角色可访问）：增删改查、模板下载与 Excel 批量导入。
 */
@Tag(name = "管理端-单词管理")
@RestController
@RequestMapping("/api/admin/vocabularies")
@RequiredArgsConstructor
public class AdminVocabularyController {

    private static final MediaType XLSX_MEDIA_TYPE =
            MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");

    private final VocabularyService vocabularyService;

    /**
     * 分页查询单词列表，支持按单元筛选和关键字搜索。
     *
     * @param unitId   单元 ID，可空
     * @param keyword  单词/释义关键字，可空
     * @param page     页码，默认 1
     * @param pageSize 每页条数，默认 10
     * @return 分页单词列表
     */
    @Operation(summary = "分页查询单词")
    @GetMapping
    public Result<PageResponse<VocabularyResponse>> page(
            @RequestParam(required = false) Long unitId,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") long page,
            @RequestParam(defaultValue = "10") long pageSize) {
        return Result.success(vocabularyService.listPage(unitId, keyword, page, pageSize));
    }

    /**
     * 新增单词。
     *
     * @param request 单词参数
     * @return 新建的单词
     */
    @Operation(summary = "新增单词")
    @PostMapping
    public Result<VocabularyResponse> create(@Valid @RequestBody VocabularySaveRequest request) {
        return Result.success(vocabularyService.create(request));
    }

    /**
     * 编辑单词。
     *
     * @param id      单词 ID
     * @param request 单词参数
     * @return 更新后的单词
     */
    @Operation(summary = "编辑单词")
    @PutMapping("/{id}")
    public Result<VocabularyResponse> update(@PathVariable Long id, @Valid @RequestBody VocabularySaveRequest request) {
        return Result.success(vocabularyService.update(id, request));
    }

    /**
     * 删除单词。
     *
     * @param id 单词 ID
     * @return 成功响应
     */
    @Operation(summary = "删除单词")
    @DeleteMapping("/{id}")
    public Result<Void> delete(@PathVariable Long id) {
        vocabularyService.delete(id);
        return Result.success();
    }

    /**
     * 下载单词导入模板（.xlsx）。
     *
     * @return 模板文件响应
     */
    @Operation(summary = "下载单词导入模板")
    @GetMapping("/import-template")
    public ResponseEntity<byte[]> downloadTemplate() {
        byte[] bytes = vocabularyService.buildImportTemplate();
        ContentDisposition disposition = ContentDisposition.attachment()
                .filename("单词导入模板.xlsx", StandardCharsets.UTF_8)
                .build();
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION, disposition.toString())
                .contentType(XLSX_MEDIA_TYPE)
                .body(bytes);
    }

    /**
     * 上传 Excel 批量导入单词到指定单元。
     *
     * @param unitId 目标单元 ID
     * @param file   .xlsx 文件
     * @return 导入结果
     */
    @Operation(summary = "批量导入单词")
    @PostMapping(value = "/import", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Result<VocabularyImportResult> importVocabularies(
            @RequestParam Long unitId,
            @RequestPart("file") MultipartFile file) {
        return Result.success(vocabularyService.importVocabularies(unitId, file));
    }
}
