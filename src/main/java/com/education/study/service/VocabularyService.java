package com.education.study.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.education.common.BusinessException;
import com.education.common.ErrorCode;
import com.education.common.PageResponse;
import com.education.study.dto.ImportError;
import com.education.study.dto.VocabularyImportResult;
import com.education.study.dto.VocabularyResponse;
import com.education.study.dto.VocabularySaveRequest;
import com.education.study.entity.Vocabulary;
import com.education.study.entity.VocabularyLearning;
import com.education.study.mapper.VocabularyLearningMapper;
import com.education.study.mapper.VocabularyMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.DataFormatter;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 单词业务服务：管理端单词分页与增删改、Excel 模板导出与批量导入。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VocabularyService {

    private static final String DIFFICULTY_BASIC = "BASIC";
    private static final String DIFFICULTY_IMPROVE = "IMPROVE";
    private static final String DIFFICULTY_TRICKY = "TRICKY";
    private static final Set<String> DIFFICULTY_CODES = Set.of(DIFFICULTY_BASIC, DIFFICULTY_IMPROVE, DIFFICULTY_TRICKY);
    private static final Map<String, String> DIFFICULTY_LABELS = Map.of(
            "基础", DIFFICULTY_BASIC,
            "提高", DIFFICULTY_IMPROVE,
            "易错", DIFFICULTY_TRICKY);
    private static final List<String> TEMPLATE_HEADERS = List.of(
            "单词", "音标", "词性", "释义", "例句", "固定搭配", "难度", "音频地址（可选）");
    private static final long MAX_PAGE_SIZE = 100;

    private final VocabularyMapper vocabularyMapper;
    private final VocabularyLearningMapper vocabularyLearningMapper;
    private final StudyUnitService studyUnitService;

    /**
     * 管理端分页查询单词，可按单元筛选、按单词或释义关键字搜索。
     * 页码小于 1 时按 1 处理，每页条数限制在 1~100。
     *
     * @param unitId   单元 ID，可空
     * @param keyword  单词/释义关键字，可空
     * @param page     页码
     * @param pageSize 每页条数
     * @return 分页单词列表
     */
    public PageResponse<VocabularyResponse> listPage(Long unitId, String keyword, long page, long pageSize) {
        long currentPage = Math.max(page, 1);
        long size = Math.min(Math.max(pageSize, 1), MAX_PAGE_SIZE);

        LambdaQueryWrapper<Vocabulary> wrapper = Wrappers.lambdaQuery();
        wrapper.eq(unitId != null, Vocabulary::getUnitId, unitId);
        if (StringUtils.hasText(keyword)) {
            String trimmed = keyword.trim();
            wrapper.and(w -> w.like(Vocabulary::getWord, trimmed).or().like(Vocabulary::getMeaning, trimmed));
        }
        wrapper.orderByAsc(Vocabulary::getSortOrder, Vocabulary::getId);

        long total = vocabularyMapper.selectCount(wrapper);
        long offset = (currentPage - 1) * size;
        List<VocabularyResponse> list = vocabularyMapper
                .selectList(wrapper.last("LIMIT " + offset + ", " + size))
                .stream()
                .map(VocabularyResponse::from)
                .toList();
        return new PageResponse<>(list, total, currentPage, size);
    }

    /**
     * 新增单词：校验所属单元存在、同单元下单词不重复，并归一化难度与可选字段。
     *
     * @param request 单词参数
     * @return 新建的单词响应
     */
    public VocabularyResponse create(VocabularySaveRequest request) {
        studyUnitService.getRequiredUnit(request.unitId());
        String word = request.word().trim();
        checkWordUnique(request.unitId(), word, null);
        String difficulty = resolveDifficulty(request.difficulty());
        if (difficulty == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "难度只能是基础、提高或易错");
        }

        Vocabulary vocabulary = new Vocabulary();
        applyFields(vocabulary, request, word, difficulty);
        vocabularyMapper.insert(vocabulary);
        return VocabularyResponse.from(vocabulary);
    }

    /**
     * 编辑单词：校验单词存在、所属单元存在且同单元下单词不重复。
     *
     * @param id      单词 ID
     * @param request 单词参数
     * @return 更新后的单词响应
     */
    public VocabularyResponse update(Long id, VocabularySaveRequest request) {
        Vocabulary vocabulary = getRequiredVocabulary(id);
        studyUnitService.getRequiredUnit(request.unitId());
        String word = request.word().trim();
        checkWordUnique(request.unitId(), word, id);
        String difficulty = resolveDifficulty(request.difficulty());
        if (difficulty == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST.getCode(), "难度只能是基础、提高或易错");
        }

        applyFields(vocabulary, request, word, difficulty);
        vocabularyMapper.updateById(vocabulary);
        return VocabularyResponse.from(vocabulary);
    }

    /**
     * 删除单词：同时删除所有学生对该单词的学习记录，避免产生孤儿数据。
     *
     * @param id 单词 ID
     */
    @Transactional(rollbackFor = Exception.class)
    public void delete(Long id) {
        getRequiredVocabulary(id);
        vocabularyLearningMapper.delete(
                Wrappers.<VocabularyLearning>lambdaQuery().eq(VocabularyLearning::getVocabularyId, id));
        vocabularyMapper.deleteById(id);
    }

    /**
     * 生成 Excel 导入模板（.xlsx），包含表头、一条示例数据与列宽设置。
     *
     * @return 模板文件字节数组
     */
    public byte[] buildImportTemplate() {
        try (Workbook workbook = new XSSFWorkbook(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            Sheet sheet = workbook.createSheet("单词导入");
            Row header = sheet.createRow(0);
            for (int i = 0; i < TEMPLATE_HEADERS.size(); i++) {
                header.createCell(i).setCellValue(TEMPLATE_HEADERS.get(i));
                sheet.setColumnWidth(i, i == 3 || i == 4 || i == 5 ? 32 * 256 : 18 * 256);
            }
            Row example = sheet.createRow(1);
            List<String> exampleValues = List.of("example", "/ɪɡˈzɑːmpl/", "n.", "例子；榜样",
                    "This is a good example.", "for example", "基础", "");
            for (int i = 0; i < exampleValues.size(); i++) {
                example.createCell(i).setCellValue(exampleValues.get(i));
            }
            workbook.write(output);
            return output.toByteArray();
        } catch (IOException ex) {
            log.error("生成单词导入模板失败", ex);
            throw new BusinessException(ErrorCode.INTERNAL_ERROR);
        }
    }

    /**
     * 解析 Excel 并批量导入单词到指定单元。
     * 采用整批校验、全部通过才写入的策略：存在任意错误行时返回失败明细且不写入任何数据。
     * 校验项包括：必填、字段长度、难度值、同单元已存在单词、文件内重复单词。
     *
     * @param unitId 目标单元 ID
     * @param file   上传的 .xlsx 文件
     * @return 导入结果（成功条数或失败行明细）
     */
    @Transactional(rollbackFor = Exception.class)
    public VocabularyImportResult importVocabularies(Long unitId, MultipartFile file) {
        studyUnitService.getRequiredUnit(unitId);
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.IMPORT_FILE_EMPTY);
        }
        String filename = file.getOriginalFilename();
        if (filename == null || !filename.toLowerCase(Locale.ROOT).endsWith(".xlsx")) {
            throw new BusinessException(ErrorCode.IMPORT_FILE_INVALID);
        }

        try (InputStream input = file.getInputStream(); Workbook workbook = new XSSFWorkbook(input)) {
            Sheet sheet = workbook.getSheetAt(0);
            DataFormatter formatter = new DataFormatter();
            validateHeader(sheet.getRow(0), formatter);

            Set<String> existingWords = vocabularyMapper.selectList(
                            Wrappers.<Vocabulary>lambdaQuery().eq(Vocabulary::getUnitId, unitId))
                    .stream()
                    .map(v -> v.getWord().trim().toLowerCase(Locale.ROOT))
                    .collect(Collectors.toCollection(HashSet::new));
            Set<String> fileWords = new HashSet<>();
            List<ImportError> errors = new ArrayList<>();
            List<Vocabulary> pending = new ArrayList<>();

            for (int rowIndex = 1; rowIndex <= sheet.getLastRowNum(); rowIndex++) {
                Row row = sheet.getRow(rowIndex);
                if (row == null) {
                    continue;
                }
                List<String> values = new ArrayList<>();
                boolean allBlank = true;
                for (int col = 0; col < TEMPLATE_HEADERS.size(); col++) {
                    String value = cellValue(row, col, formatter);
                    values.add(value);
                    if (StringUtils.hasText(value)) {
                        allBlank = false;
                    }
                }
                if (allBlank) {
                    continue;
                }
                int excelRow = rowIndex + 1;
                String word = values.get(0);
                String phonetic = values.get(1);
                String partOfSpeech = values.get(2);
                String meaning = values.get(3);
                String example = values.get(4);
                String collocation = values.get(5);
                String difficultyRaw = values.get(6);
                String audioUrl = values.get(7);

                if (!StringUtils.hasText(word)) {
                    errors.add(new ImportError(excelRow, "单词不能为空"));
                    continue;
                }
                if (!StringUtils.hasText(meaning)) {
                    errors.add(new ImportError(excelRow, "释义不能为空"));
                    continue;
                }
                String fieldError = validateLengths(word, phonetic, partOfSpeech, meaning, example, collocation, audioUrl);
                if (fieldError != null) {
                    errors.add(new ImportError(excelRow, fieldError));
                    continue;
                }
                String difficulty = resolveDifficulty(difficultyRaw);
                if (difficulty == null) {
                    errors.add(new ImportError(excelRow, "难度只能是基础、提高或易错"));
                    continue;
                }
                String wordKey = word.toLowerCase(Locale.ROOT);
                if (existingWords.contains(wordKey)) {
                    errors.add(new ImportError(excelRow, "该单元下单词已存在"));
                    continue;
                }
                if (!fileWords.add(wordKey)) {
                    errors.add(new ImportError(excelRow, "文件内单词重复"));
                    continue;
                }

                Vocabulary vocabulary = new Vocabulary();
                vocabulary.setUnitId(unitId);
                vocabulary.setWord(word);
                vocabulary.setPhonetic(blankToNull(phonetic));
                vocabulary.setPartOfSpeech(blankToNull(partOfSpeech));
                vocabulary.setMeaning(meaning);
                vocabulary.setExample(blankToNull(example));
                vocabulary.setCollocation(blankToNull(collocation));
                vocabulary.setDifficulty(difficulty);
                vocabulary.setAudioUrl(blankToNull(audioUrl));
                vocabulary.setSortOrder(pending.size() + 1);
                pending.add(vocabulary);
            }

            if (!errors.isEmpty()) {
                return new VocabularyImportResult(0, errors.size(), errors);
            }
            if (pending.isEmpty()) {
                throw new BusinessException(ErrorCode.IMPORT_FILE_EMPTY);
            }
            pending.forEach(vocabularyMapper::insert);
            return new VocabularyImportResult(pending.size(), 0, List.of());
        } catch (BusinessException ex) {
            throw ex;
        } catch (IOException | RuntimeException ex) {
            log.warn("解析单词导入文件失败: {}", ex.getMessage());
            throw new BusinessException(ErrorCode.IMPORT_FILE_INVALID);
        }
    }

    /**
     * 按 ID 查询单词，不存在时抛出「单词不存在」业务异常。
     *
     * @param id 单词 ID
     * @return 单词实体
     */
    public Vocabulary getRequiredVocabulary(Long id) {
        Vocabulary vocabulary = id == null ? null : vocabularyMapper.selectById(id);
        if (vocabulary == null) {
            throw new BusinessException(ErrorCode.VOCABULARY_NOT_FOUND);
        }
        return vocabulary;
    }

    /**
     * 校验同单元下单词唯一，编辑时排除自身。
     *
     * @param unitId    单元 ID
     * @param word      单词
     * @param excludeId 编辑时排除的单词 ID，新增传 null
     */
    private void checkWordUnique(Long unitId, String word, Long excludeId) {
        LambdaQueryWrapper<Vocabulary> wrapper = Wrappers.<Vocabulary>lambdaQuery()
                .eq(Vocabulary::getUnitId, unitId)
                .eq(Vocabulary::getWord, word)
                .ne(excludeId != null, Vocabulary::getId, excludeId);
        if (vocabularyMapper.selectCount(wrapper) > 0) {
            throw new BusinessException(ErrorCode.VOCABULARY_WORD_DUPLICATE);
        }
    }

    /**
     * 把请求字段写入单词实体，统一做去空格、空串转 null 与默认排序。
     *
     * @param vocabulary 目标实体
     * @param request    请求参数
     * @param word       已去空格的单词
     * @param difficulty 已归一化的难度编码
     */
    private void applyFields(Vocabulary vocabulary, VocabularySaveRequest request, String word, String difficulty) {
        vocabulary.setUnitId(request.unitId());
        vocabulary.setWord(word);
        vocabulary.setPhonetic(blankToNull(request.phonetic()));
        vocabulary.setPartOfSpeech(blankToNull(request.partOfSpeech()));
        vocabulary.setMeaning(request.meaning().trim());
        vocabulary.setExample(blankToNull(request.example()));
        vocabulary.setCollocation(blankToNull(request.collocation()));
        vocabulary.setDifficulty(difficulty);
        vocabulary.setAudioUrl(blankToNull(request.audioUrl()));
        vocabulary.setSortOrder(request.sortOrder() == null ? 0 : request.sortOrder());
    }

    /**
     * 归一化难度：支持编码（BASIC/IMPROVE/TRICKY）与中文（基础/提高/易错），空值默认 BASIC；非法值返回 null。
     *
     * @param raw 原始难度值
     * @return 难度编码，非法时返回 null
     */
    private String resolveDifficulty(String raw) {
        if (!StringUtils.hasText(raw)) {
            return DIFFICULTY_BASIC;
        }
        String trimmed = raw.trim();
        String upper = trimmed.toUpperCase(Locale.ROOT);
        if (DIFFICULTY_CODES.contains(upper)) {
            return upper;
        }
        return DIFFICULTY_LABELS.get(trimmed);
    }

    /**
     * 校验模板表头是否与当前模板一致。
     *
     * @param header    表头行
     * @param formatter 单元格格式化器
     */
    private void validateHeader(Row header, DataFormatter formatter) {
        if (header == null) {
            throw new BusinessException(ErrorCode.IMPORT_FILE_INVALID);
        }
        for (int i = 0; i < TEMPLATE_HEADERS.size(); i++) {
            if (!TEMPLATE_HEADERS.get(i).equals(cellValue(header, i, formatter))) {
                throw new BusinessException(ErrorCode.IMPORT_FILE_INVALID);
            }
        }
    }

    /**
     * 读取单元格文本并去除首尾空白，空单元格返回空串。
     *
     * @param row       行
     * @param col       列索引
     * @param formatter 单元格格式化器
     * @return 单元格文本
     */
    private String cellValue(Row row, int col, DataFormatter formatter) {
        Cell cell = row.getCell(col);
        return cell == null ? "" : formatter.formatCellValue(cell).trim();
    }

    /**
     * 校验导入行各字段长度是否超出数据库与业务限制。
     *
     * @return 校验失败原因，全部合法返回 null
     */
    private String validateLengths(String word, String phonetic, String partOfSpeech, String meaning,
                                   String example, String collocation, String audioUrl) {
        if (word.length() > 128) {
            return "单词长度不能超过128个字符";
        }
        if (phonetic.length() > 128) {
            return "音标长度不能超过128个字符";
        }
        if (partOfSpeech.length() > 32) {
            return "词性长度不能超过32个字符";
        }
        if (meaning.length() > 500) {
            return "释义长度不能超过500个字符";
        }
        if (example.length() > 1000) {
            return "例句长度不能超过1000个字符";
        }
        if (collocation.length() > 500) {
            return "固定搭配长度不能超过500个字符";
        }
        if (audioUrl.length() > 500) {
            return "音频地址长度不能超过500个字符";
        }
        return null;
    }

    /**
     * 空白字符串转 null，非空字符串去首尾空格。
     *
     * @param value 原始值
     * @return 处理后的值
     */
    private String blankToNull(String value) {
        return StringUtils.hasText(value) ? value.trim() : null;
    }
}
