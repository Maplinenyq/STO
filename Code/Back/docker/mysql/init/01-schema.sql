USE sto;

CREATE TABLE IF NOT EXISTS sys_user (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(64)  NOT NULL COMMENT '登录名',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
    real_name   VARCHAR(64)  DEFAULT NULL COMMENT '姓名',
    role        VARCHAR(20)  NOT NULL DEFAULT 'STUDENT' COMMENT 'STUDENT/TEACHER/ADMIN',
    email       VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 0 禁用',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username),
    UNIQUE KEY uk_phone (phone),
    KEY idx_role (role)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户表';

CREATE TABLE IF NOT EXISTS course (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(128) NOT NULL COMMENT '课程名称',
    code        VARCHAR(64)  DEFAULT NULL COMMENT '课程编号',
    description VARCHAR(512) DEFAULT NULL COMMENT '课程简介',
    teacher_id  BIGINT       NOT NULL COMMENT '授课教师',
    status      VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE' COMMENT 'ACTIVE/ARCHIVED',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_teacher (teacher_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课程表';

CREATE TABLE IF NOT EXISTS courseware_folder (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    course_id   BIGINT       NOT NULL COMMENT '所属课程',
    parent_id   BIGINT       DEFAULT NULL COMMENT '父文件夹，NULL 为根目录',
    user_id     BIGINT       DEFAULT NULL COMMENT '所有者，NULL 为教师/管理员共享，否则为学生个人文件夹',
    name        VARCHAR(128) NOT NULL COMMENT '文件夹名称',
    pinned      TINYINT      NOT NULL DEFAULT 0 COMMENT '1 置顶',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_course_parent (course_id, parent_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课件文件夹';

CREATE TABLE IF NOT EXISTS courseware (
    id          BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    course_id   BIGINT        NOT NULL COMMENT '所属课程',
    folder_id   BIGINT        DEFAULT NULL COMMENT '所属文件夹，NULL 为根目录',
    file_name   VARCHAR(255)  NOT NULL COMMENT '原始文件名',
    file_path   VARCHAR(512)  NOT NULL COMMENT '相对存储路径',
    file_type   VARCHAR(16)   NOT NULL COMMENT 'pptx/pdf',
    file_size   BIGINT        NOT NULL DEFAULT 0 COMMENT '字节数',
    status      VARCHAR(20)   NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/PARSING/READY/FAILED',
    chunk_count INT           NOT NULL DEFAULT 0 COMMENT '切片数量',
    slide_count INT           NOT NULL DEFAULT 0 COMMENT '幻灯片页图数量',
    view_count  INT           NOT NULL DEFAULT 0 COMMENT '浏览次数（打开预览弹窗次数）',
    pinned      TINYINT       NOT NULL DEFAULT 0 COMMENT '1 置顶',
    error_msg   VARCHAR(1024) DEFAULT NULL COMMENT '失败原因',
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_course_status (course_id, status),
    KEY idx_folder (folder_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课件表';

CREATE TABLE IF NOT EXISTS courseware_favorite (
    id            BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id       BIGINT   NOT NULL COMMENT '用户 ID',
    courseware_id BIGINT   NOT NULL COMMENT '课件 ID',
    folder_id     BIGINT   DEFAULT NULL COMMENT '个人文件夹 ID，NULL 为未分类',
    created_at    DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_courseware (user_id, courseware_id),
    KEY idx_courseware (courseware_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '课件收藏表';

CREATE TABLE IF NOT EXISTS teacher (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    name         VARCHAR(64)  NOT NULL COMMENT '教师名称',
    avatar_url   VARCHAR(512) DEFAULT NULL COMMENT '形象图片地址',
    model_type   VARCHAR(16)  NOT NULL DEFAULT 'image' COMMENT 'live2d/image',
    live2d_model VARCHAR(512) DEFAULT NULL COMMENT 'Live2D 模型配置路径',
    greeting     VARCHAR(512) DEFAULT NULL COMMENT '开场白',
    tags         VARCHAR(255) DEFAULT NULL COMMENT '标签，逗号分隔',
    sort_order   INT          NOT NULL DEFAULT 0 COMMENT '排序值，越小越靠前',
    enabled      TINYINT      NOT NULL DEFAULT 1 COMMENT '1 启用 0 停用',
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_enabled_sort (enabled, sort_order)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '教师表';

CREATE TABLE IF NOT EXISTS user_teacher (
    id         BIGINT   NOT NULL AUTO_INCREMENT COMMENT '主键',
    user_id    BIGINT   NOT NULL COMMENT '用户 ID',
    teacher_id BIGINT   NOT NULL COMMENT '选择的教师 ID',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user (user_id),
    KEY idx_teacher (teacher_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '学生选择的教师';
