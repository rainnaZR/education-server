-- 学习单元表：按教材版本与学期维护单元，作为单词、题目等内容的归属容器
CREATE TABLE study_unit (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    subject VARCHAR(32) NOT NULL COMMENT '学科，如英语',
    textbook_version VARCHAR(64) NOT NULL COMMENT '教材版本，如人教版',
    semester VARCHAR(32) NOT NULL COMMENT '学期，如八年级上册',
    unit_no INT NOT NULL COMMENT '单元序号',
    title VARCHAR(128) NOT NULL COMMENT '单元标题',
    is_current TINYINT NOT NULL DEFAULT 0 COMMENT '是否当前学习单元：1-是，0-否',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    status TINYINT NOT NULL DEFAULT 1 COMMENT '状态：1-启用，0-停用',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_study_unit_no (subject, textbook_version, semester, unit_no),
    KEY idx_study_unit_semester (semester)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学习单元表';

-- 单词表：隶属于学习单元
CREATE TABLE vocabulary (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    unit_id BIGINT UNSIGNED NOT NULL COMMENT '所属单元ID',
    word VARCHAR(128) NOT NULL COMMENT '单词或短语',
    phonetic VARCHAR(128) DEFAULT NULL COMMENT '音标',
    part_of_speech VARCHAR(32) DEFAULT NULL COMMENT '词性',
    meaning VARCHAR(500) NOT NULL COMMENT '释义',
    example VARCHAR(1000) DEFAULT NULL COMMENT '例句',
    collocation VARCHAR(500) DEFAULT NULL COMMENT '固定搭配',
    difficulty VARCHAR(16) NOT NULL DEFAULT 'BASIC' COMMENT '难度：BASIC-基础，IMPROVE-提高，TRICKY-易错',
    audio_url VARCHAR(500) DEFAULT NULL COMMENT '发音音频地址，可空（为空时前端使用浏览器朗读兜底）',
    sort_order INT NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_vocabulary_unit_word (unit_id, word),
    KEY idx_vocabulary_unit_id (unit_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='单词表';

-- 学生单词学习记录表：记录记忆卡自评、听写次数与掌握度
CREATE TABLE vocabulary_learning (
    id BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键ID',
    student_id BIGINT UNSIGNED NOT NULL COMMENT '学生用户ID',
    vocabulary_id BIGINT UNSIGNED NOT NULL COMMENT '单词ID',
    mastery TINYINT NOT NULL DEFAULT 0 COMMENT '掌握度：0-未学，1-认识，2-会拼，3-会用',
    card_status VARCHAR(16) DEFAULT NULL COMMENT '最近一次记忆卡自评：KNOWN-认识，FUZZY-模糊，UNKNOWN-不认识',
    dictation_correct_count INT NOT NULL DEFAULT 0 COMMENT '听写正确次数',
    dictation_wrong_count INT NOT NULL DEFAULT 0 COMMENT '听写错误次数',
    last_study_at DATETIME DEFAULT NULL COMMENT '最近学习时间',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_vocabulary_learning_student_vocab (student_id, vocabulary_id),
    KEY idx_vocabulary_learning_student_id (student_id),
    KEY idx_vocabulary_learning_vocabulary_id (vocabulary_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci COMMENT='学生单词学习记录表';
