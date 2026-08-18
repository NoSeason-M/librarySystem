-- ============================================================================
-- 图书管理系统 - 数据库结构初始化脚本（建表）
-- 技术栈: MySQL 8.0 + InnoDB + utf8mb4
--
-- 使用方法（先建表，再插数据）:
--   1. mysql -u root -p123456 < init.sql
--   2. mysql -u root -p123456 < seed_data.sql
--
-- 共 24 张表，含表结构与外键约束；不含任何业务数据。
-- 若从旧版本数据库升级（book_info 表缺少 read_url 字段），见文件末尾"旧库升级"。
-- ============================================================================

-- 创建数据库
CREATE DATABASE IF NOT EXISTS library_system
    DEFAULT CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE library_system;
SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ============================================================================
-- 1. 系统管理基础表
-- ============================================================================

-- 1.1 系统用户表
DROP TABLE IF EXISTS sys_user;
CREATE TABLE sys_user (
    id              BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '用户ID',
    username        VARCHAR(50)     NOT NULL                    COMMENT '用户名',
    password        VARCHAR(255)    NOT NULL                    COMMENT '密码(BCrypt加密)',
    real_name       VARCHAR(50)     NOT NULL                    COMMENT '真实姓名',
    email           VARCHAR(100)    DEFAULT NULL                COMMENT '邮箱',
    phone           VARCHAR(20)     DEFAULT NULL                COMMENT '手机号',
    avatar          VARCHAR(255)    DEFAULT NULL                COMMENT '头像URL',
    gender          TINYINT         DEFAULT 0                   COMMENT '性别(0未知/1男/2女)',
    status          TINYINT         DEFAULT 1                   COMMENT '状态(0禁用/1启用)',
    failed_login    INT             DEFAULT 0                   COMMENT '连续登录失败次数',
    last_login_ip   VARCHAR(50)     DEFAULT NULL                COMMENT '最后登录IP',
    last_login_time DATETIME        DEFAULT NULL                COMMENT '最后登录时间',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted         TINYINT         DEFAULT 0                   COMMENT '逻辑删除(0未删/1已删)',
    UNIQUE KEY uk_username (username),
    INDEX idx_status (status),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统用户表';

-- 1.2 角色表
DROP TABLE IF EXISTS sys_role;
CREATE TABLE sys_role (
    id          BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '角色ID',
    name        VARCHAR(50)     NOT NULL                    COMMENT '角色名称',
    code        VARCHAR(50)     NOT NULL                    COMMENT '角色编码(ROLE_ADMIN/ROLE_LIBRARIAN/ROLE_CATALOGER/ROLE_READER)',
    description VARCHAR(255)    DEFAULT NULL                COMMENT '角色描述',
    sort        INT             DEFAULT 0                   COMMENT '排序号',
    status      TINYINT         DEFAULT 1                   COMMENT '状态(0禁用/1启用)',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

-- 1.3 用户角色关联表
DROP TABLE IF EXISTS sys_user_role;
CREATE TABLE sys_user_role (
    id      BIGINT  AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT  NOT NULL COMMENT '用户ID',
    role_id BIGINT  NOT NULL COMMENT '角色ID',
    UNIQUE KEY uk_user_role (user_id, role_id),
    INDEX idx_user_id (user_id),
    INDEX idx_role_id (role_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';

-- 1.4 菜单权限表
DROP TABLE IF EXISTS sys_menu;
CREATE TABLE sys_menu (
    id          BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '菜单ID',
    name        VARCHAR(100)    NOT NULL                    COMMENT '菜单名称',
    permission  VARCHAR(100)    DEFAULT NULL                COMMENT '权限标识(如 book:create)',
    path        VARCHAR(200)    DEFAULT NULL                COMMENT '前端路由路径(目录/菜单类型)',
    component   VARCHAR(255)    DEFAULT NULL                COMMENT '组件路径(菜单类型)',
    query       VARCHAR(255)    DEFAULT NULL                COMMENT '路由参数',
    parent_id   BIGINT          DEFAULT 0                   COMMENT '父菜单ID(0为顶级)',
    icon        VARCHAR(50)     DEFAULT NULL                COMMENT '图标',
    type        TINYINT         NOT NULL DEFAULT 1          COMMENT '类型(0目录/1菜单/2按钮)',
    sort        INT             DEFAULT 0                   COMMENT '排序号',
    visible     TINYINT         DEFAULT 1                   COMMENT '是否可见(0隐藏/1显示)',
    status      TINYINT         DEFAULT 1                   COMMENT '状态(0禁用/1启用)',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_parent_id (parent_id),
    INDEX idx_type (type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='菜单权限表';

-- 1.5 角色菜单关联表
DROP TABLE IF EXISTS sys_role_menu;
CREATE TABLE sys_role_menu (
    id      BIGINT  AUTO_INCREMENT PRIMARY KEY,
    role_id BIGINT  NOT NULL COMMENT '角色ID',
    menu_id BIGINT  NOT NULL COMMENT '菜单ID',
    UNIQUE KEY uk_role_menu (role_id, menu_id),
    INDEX idx_role_id (role_id),
    INDEX idx_menu_id (menu_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色菜单关联表';

-- 1.6 系统参数配置表
DROP TABLE IF EXISTS sys_config;
CREATE TABLE sys_config (
    id           BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '参数ID',
    config_key   VARCHAR(100)    NOT NULL                    COMMENT '配置键',
    config_value VARCHAR(500)    DEFAULT NULL                COMMENT '配置值',
    config_type  TINYINT         DEFAULT 1                   COMMENT '配置类型(0系统内置/1自定义)',
    remark       VARCHAR(200)    DEFAULT NULL                COMMENT '备注',
    create_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_config_key (config_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='系统参数配置表';

-- 1.7 数据字典表
DROP TABLE IF EXISTS sys_dict;
CREATE TABLE sys_dict (
    id          BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '字典ID',
    dict_code   VARCHAR(50)     NOT NULL                    COMMENT '字典编码',
    dict_name   VARCHAR(100)    NOT NULL                    COMMENT '字典名称',
    description VARCHAR(200)    DEFAULT NULL                COMMENT '描述',
    status      TINYINT         DEFAULT 1                   COMMENT '状态(0禁用/1启用)',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_dict_code (dict_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据字典表';

-- 1.8 字典项表
DROP TABLE IF EXISTS sys_dict_item;
CREATE TABLE sys_dict_item (
    id           BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '字典项ID',
    dict_code    VARCHAR(50)     NOT NULL                    COMMENT '所属字典编码',
    item_label   VARCHAR(100)    NOT NULL                    COMMENT '字典项标签',
    item_value   VARCHAR(100)    NOT NULL                    COMMENT '字典项值',
    sort         INT             DEFAULT 0                   COMMENT '排序号',
    status       TINYINT         DEFAULT 1                   COMMENT '状态(0禁用/1启用)',
    default_flag TINYINT         DEFAULT 0                   COMMENT '是否默认(0否/1是)',
    remark       VARCHAR(200)    DEFAULT NULL                COMMENT '备注',
    create_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_dict_code (dict_code),
    INDEX idx_sort (sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='字典项表';

-- 1.9 操作日志表
DROP TABLE IF EXISTS sys_operation_log;
CREATE TABLE sys_operation_log (
    id              BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '日志ID',
    user_id         BIGINT          DEFAULT NULL                COMMENT '操作用户ID',
    username        VARCHAR(50)     DEFAULT NULL                COMMENT '操作用户名',
    operation       VARCHAR(200)    NOT NULL                    COMMENT '操作描述',
    module          VARCHAR(50)     NOT NULL                    COMMENT '所属模块(book/borrow/reader/system/auth)',
    request_ip      VARCHAR(50)     DEFAULT NULL                COMMENT '请求IP',
    request_method  VARCHAR(10)     DEFAULT NULL                COMMENT '请求方式(GET/POST/PUT/DELETE)',
    request_url     VARCHAR(255)    DEFAULT NULL                COMMENT '请求URL',
    request_params  TEXT            DEFAULT NULL                COMMENT '请求参数',
    result          VARCHAR(20)     DEFAULT NULL                COMMENT '操作结果(success/fail)',
    duration        INT             DEFAULT NULL                COMMENT '耗时(ms)',
    error_msg       TEXT            DEFAULT NULL                COMMENT '错误信息',
    create_time     DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_user_id (user_id),
    INDEX idx_module (module),
    INDEX idx_operation (operation),
    INDEX idx_create_time (create_time),
    INDEX idx_result (result)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';

-- 1.10 数据备份记录表
DROP TABLE IF EXISTS sys_backup;
CREATE TABLE sys_backup (
    id            BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '备份ID',
    file_name     VARCHAR(200)    NOT NULL                    COMMENT '备份文件名',
    file_path     VARCHAR(500)    NOT NULL                    COMMENT '文件存储路径',
    file_size     BIGINT          DEFAULT 0                   COMMENT '文件大小(字节)',
    backup_type   VARCHAR(20)     DEFAULT 'manual'            COMMENT '备份类型(manual手动/auto自动)',
    backup_status TINYINT         DEFAULT 0                   COMMENT '状态(0进行中/1成功/2失败)',
    description   VARCHAR(200)    DEFAULT NULL                COMMENT '备份说明',
    create_by     BIGINT          DEFAULT NULL                COMMENT '创建人ID',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_create_time (create_time),
    INDEX idx_backup_type (backup_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='数据备份记录表';

-- ============================================================================
-- 2. 读者管理表
-- ============================================================================

-- 2.1 读者类型配置表
DROP TABLE IF EXISTS reader_type;
CREATE TABLE reader_type (
    id                 BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '类型ID',
    name               VARCHAR(50)     NOT NULL                    COMMENT '类型名称(学生/教师/校外读者)',
    code               VARCHAR(50)     NOT NULL                    COMMENT '类型编码',
    max_borrow         INT             NOT NULL DEFAULT 5          COMMENT '最大借阅数量',
    borrow_days        INT             NOT NULL DEFAULT 30         COMMENT '借阅天数',
    renew_count        INT             NOT NULL DEFAULT 1          COMMENT '续借次数限制',
    renew_days         INT             NOT NULL DEFAULT 15         COMMENT '续借天数',
    overdue_fine_rate  DECIMAL(10,2)   NOT NULL DEFAULT 0.50       COMMENT '逾期费率(元/天)',
    reservation_keep_hours INT         NOT NULL DEFAULT 48         COMMENT '预约保留时长(小时)',
    can_borrow         TINYINT         DEFAULT 1                   COMMENT '是否可以借书',
    status             TINYINT         DEFAULT 1                   COMMENT '状态(0禁用/1启用)',
    sort               INT             DEFAULT 0                   COMMENT '排序号',
    create_time        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time        DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='读者类型配置表';

-- 2.2 读者信息表
DROP TABLE IF EXISTS reader;
CREATE TABLE reader (
    id               BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '读者ID',
    user_id          BIGINT          NOT NULL                    COMMENT '关联用户ID',
    reader_no        VARCHAR(20)     NOT NULL                    COMMENT '读者证号',
    reader_type_id   BIGINT          NOT NULL                    COMMENT '读者类型ID',
    card_status      TINYINT         DEFAULT 1                   COMMENT '借阅证状态(0挂失/1正常/2冻结)',
    total_borrowed   INT             DEFAULT 0                   COMMENT '累计借阅次数',
    current_borrowed INT             DEFAULT 0                   COMMENT '当前在借数量',
    total_fines      DECIMAL(10,2)   DEFAULT 0.00               COMMENT '累计罚款金额',
    register_date    DATE            NOT NULL                    COMMENT '注册日期',
    expire_date      DATE            DEFAULT NULL                COMMENT '有效截止日期',
    remark           VARCHAR(500)    DEFAULT NULL                COMMENT '备注',
    create_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_user_id (user_id),
    UNIQUE KEY uk_reader_no (reader_no),
    INDEX idx_reader_type_id (reader_type_id),
    INDEX idx_card_status (card_status),
    INDEX idx_register_date (register_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='读者信息表';

-- ============================================================================
-- 3. 图书管理表
-- ============================================================================

-- 3.1 图书分类表
DROP TABLE IF EXISTS category;
CREATE TABLE category (
    id          BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '分类ID',
    name        VARCHAR(100)    NOT NULL                    COMMENT '分类名称',
    code        VARCHAR(50)     DEFAULT NULL                COMMENT '分类编码(中图法分类号)',
    parent_id   BIGINT          DEFAULT 0                   COMMENT '父分类ID(0为顶级)',
    level       TINYINT         DEFAULT 1                   COMMENT '层级(1/2/3)',
    sort        INT             DEFAULT 0                   COMMENT '排序号',
    status      TINYINT         DEFAULT 1                   COMMENT '状态(0禁用/1启用)',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_parent_id (parent_id),
    INDEX idx_code (code),
    INDEX idx_level (level)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图书分类表';

-- 3.2 出版社表
DROP TABLE IF EXISTS publisher;
CREATE TABLE publisher (
    id          BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '出版社ID',
    name        VARCHAR(200)    NOT NULL                    COMMENT '出版社名称',
    short_name  VARCHAR(50)     DEFAULT NULL                COMMENT '简称',
    isbn_prefix VARCHAR(10)     DEFAULT NULL                COMMENT 'ISBN前缀',
    phone       VARCHAR(20)     DEFAULT NULL                COMMENT '联系电话',
    address     VARCHAR(200)    DEFAULT NULL                COMMENT '地址',
    website     VARCHAR(200)    DEFAULT NULL                COMMENT '官网',
    sort        INT             DEFAULT 0                   COMMENT '排序号',
    status      TINYINT         DEFAULT 1                   COMMENT '状态(0禁用/1启用)',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='出版社表';

-- 3.3 馆藏地点表
DROP TABLE IF EXISTS location;
CREATE TABLE location (
    id          BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '地点ID',
    name        VARCHAR(100)    NOT NULL                    COMMENT '馆藏地点名称',
    code        VARCHAR(50)     NOT NULL                    COMMENT '地点编码',
    description VARCHAR(200)    DEFAULT NULL                COMMENT '位置描述',
    floor       VARCHAR(20)     DEFAULT NULL                COMMENT '所在楼层',
    enabled     TINYINT         DEFAULT 1                   COMMENT '是否启用(0禁用/1启用)',
    sort        INT             DEFAULT 0                   COMMENT '排序号',
    create_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='馆藏地点表';

-- 3.4 图书信息表（图书元数据）
DROP TABLE IF EXISTS book_info;
CREATE TABLE book_info (
    id               BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '图书ID',
    isbn             VARCHAR(20)     NOT NULL                    COMMENT 'ISBN(国际标准书号)',
    title            VARCHAR(200)    NOT NULL                    COMMENT '书名',
    sub_title        VARCHAR(200)    DEFAULT NULL                COMMENT '副标题',
    author           VARCHAR(200)    NOT NULL                    COMMENT '作者(多人用/分隔)',
    translator       VARCHAR(200)    DEFAULT NULL                COMMENT '译者',
    publisher_id     BIGINT          DEFAULT NULL                COMMENT '出版社ID',
    category_id      BIGINT          DEFAULT NULL                COMMENT '分类ID',
    publish_date     DATE            DEFAULT NULL                COMMENT '出版日期',
    pages            INT             DEFAULT NULL                COMMENT '页数',
    price            DECIMAL(10,2)   DEFAULT NULL                COMMENT '定价',
    binding          VARCHAR(20)     DEFAULT NULL                COMMENT '装帧(平装/精装/软精装)',
    language         VARCHAR(20)     DEFAULT 'Chinese'            COMMENT '语种',
    summary          TEXT            DEFAULT NULL                COMMENT '内容简介',
    cover_url        VARCHAR(255)    DEFAULT NULL                COMMENT '封面图片URL',
    table_of_contents TEXT           DEFAULT NULL                COMMENT '目录',
    read_url        VARCHAR(500)    DEFAULT NULL                COMMENT '在线阅读链接',
    total_copies     INT             DEFAULT 0                   COMMENT '总副本数',
    available_copies INT             DEFAULT 0                   COMMENT '可借数量',
    borrow_count     INT             DEFAULT 0                   COMMENT '累计借阅次数',
    rating           DECIMAL(2,1)    DEFAULT 0.0                COMMENT '评分(0.0~5.0)',
    rating_count     INT             DEFAULT 0                   COMMENT '评分人数',
    status           TINYINT         DEFAULT 1                   COMMENT '状态(0下架/1上架/2待审核)',
    create_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    deleted          TINYINT         DEFAULT 0                   COMMENT '逻辑删除(0未删/1已删)',
    UNIQUE KEY uk_isbn (isbn),
    INDEX idx_title (title),
    INDEX idx_author (author),
    INDEX idx_publisher_id (publisher_id),
    INDEX idx_category_id (category_id),
    INDEX idx_publish_date (publish_date),
    INDEX idx_status (status),
    INDEX idx_borrow_count (borrow_count),
    INDEX idx_available_copies (available_copies),
    FULLTEXT INDEX ft_title_author (title, author)             COMMENT '全文检索索引'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图书信息表';

-- 3.5 图书副本表（每一本实体书）
DROP TABLE IF EXISTS book_copy;
CREATE TABLE book_copy (
    id            BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '副本ID',
    book_id       BIGINT          NOT NULL                    COMMENT '所属图书ID',
    barcode       VARCHAR(50)     NOT NULL                    COMMENT '条码号(每本实体书唯一)',
    location_id   BIGINT          DEFAULT NULL                COMMENT '当前馆藏地点ID',
    status        VARCHAR(20)     NOT NULL DEFAULT 'in'       COMMENT '状态(in在馆/borrowed已借出/reserved预约中/maintenance维修中/lost丢失/discarded注销)',
    price         DECIMAL(10,2)   DEFAULT NULL                COMMENT '购入价格',
    purchase_date DATE            DEFAULT NULL                COMMENT '购入日期',
    source        VARCHAR(50)     DEFAULT NULL                COMMENT '来源(采购/捐赠/调拨)',
    damage_level  TINYINT         DEFAULT 0                   COMMENT '损坏程度(0完好/1轻微/2严重)',
    remark        VARCHAR(500)    DEFAULT NULL                COMMENT '备注',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_barcode (barcode),
    INDEX idx_book_id (book_id),
    INDEX idx_location_id (location_id),
    INDEX idx_status (status),
    INDEX idx_purchase_date (purchase_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='图书副本表';

-- ============================================================================
-- 4. 流通管理表
-- ============================================================================

-- 4.1 借阅记录表
DROP TABLE IF EXISTS borrow_record;
CREATE TABLE borrow_record (
    id            BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '借阅记录ID',
    reader_id     BIGINT          NOT NULL                    COMMENT '读者ID',
    book_copy_id  BIGINT          NOT NULL                    COMMENT '图书副本ID',
    book_info_id  BIGINT          NOT NULL                    COMMENT '图书信息ID(冗余,便于查询)',
    borrow_date   DATETIME        NOT NULL                    COMMENT '借出日期',
    due_date      DATE            NOT NULL                    COMMENT '应还日期',
    return_date   DATETIME        DEFAULT NULL                COMMENT '实际归还日期',
    renew_count   INT             DEFAULT 0                   COMMENT '续借次数',
    status        VARCHAR(20)     NOT NULL DEFAULT 'borrowed' COMMENT '状态(borrowed已借出/returned已归还/overdue逾期归还)',
    operator_id   BIGINT          DEFAULT NULL                COMMENT '操作管理员ID',
    remark        VARCHAR(500)    DEFAULT NULL                COMMENT '备注',
    create_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_reader_id (reader_id),
    INDEX idx_book_copy_id (book_copy_id),
    INDEX idx_book_info_id (book_info_id),
    INDEX idx_status (status),
    INDEX idx_due_date (due_date),
    INDEX idx_borrow_date (borrow_date),
    INDEX idx_operator_id (operator_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='借阅记录表';

-- 4.2 预约记录表
DROP TABLE IF EXISTS reservation;
CREATE TABLE reservation (
    id               BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '预约ID',
    reader_id        BIGINT          NOT NULL                    COMMENT '读者ID',
    book_info_id     BIGINT          NOT NULL                    COMMENT '图书ID',
    book_copy_id     BIGINT          DEFAULT NULL                COMMENT '分配到的副本ID(有书可借时填充)',
    reserve_date     DATETIME        NOT NULL                    COMMENT '预约时间',
    expire_date      DATETIME        DEFAULT NULL                COMMENT '预约过期时间',
    status           VARCHAR(20)     NOT NULL DEFAULT 'waiting'  COMMENT '状态(waiting等待中/ready待取书/fulfilled已完成/cancelled已取消/expired已过期)',
    pick_location_id BIGINT          DEFAULT NULL                COMMENT '取书地点ID',
    operator_id      BIGINT          DEFAULT NULL                COMMENT '操作员ID(取书确认时记录)',
    remark           VARCHAR(500)    DEFAULT NULL                COMMENT '备注',
    create_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_reader_id (reader_id),
    INDEX idx_book_info_id (book_info_id),
    INDEX idx_book_copy_id (book_copy_id),
    INDEX idx_status (status),
    INDEX idx_reserve_date (reserve_date),
    INDEX idx_expire_date (expire_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='预约记录表';

-- 4.3 罚款记录表
DROP TABLE IF EXISTS fine_record;
CREATE TABLE fine_record (
    id               BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '罚款ID',
    reader_id        BIGINT          NOT NULL                    COMMENT '读者ID',
    borrow_record_id BIGINT          DEFAULT NULL                COMMENT '关联借阅记录ID',
    fine_type        VARCHAR(20)     NOT NULL                    COMMENT '罚款类型(overdue逾期/damage损坏/lost丢失)',
    amount           DECIMAL(10,2)   NOT NULL                    COMMENT '罚款金额',
    paid             TINYINT         DEFAULT 0                   COMMENT '是否已缴(0未缴/1已缴)',
    paid_date        DATETIME        DEFAULT NULL                COMMENT '缴费日期',
    operator_id      BIGINT          DEFAULT NULL                COMMENT '收费管理员ID',
    waive            TINYINT         DEFAULT 0                   COMMENT '是否豁免(0否/1是)',
    waive_reason     VARCHAR(200)    DEFAULT NULL                COMMENT '豁免原因',
    remark           VARCHAR(500)    DEFAULT NULL                COMMENT '备注',
    create_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time      DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_reader_id (reader_id),
    INDEX idx_borrow_record_id (borrow_record_id),
    INDEX idx_fine_type (fine_type),
    INDEX idx_paid (paid),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='罚款记录表';

-- ============================================================================
-- 5. 读者端功能表
-- ============================================================================

-- 5.1 收藏表
DROP TABLE IF EXISTS favorite;
CREATE TABLE favorite (
    id          BIGINT  AUTO_INCREMENT PRIMARY KEY,
    reader_id   BIGINT  NOT NULL COMMENT '读者ID',
    book_info_id BIGINT NOT NULL COMMENT '图书ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_reader_book (reader_id, book_info_id),
    INDEX idx_reader_id (reader_id),
    INDEX idx_book_info_id (book_info_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='收藏表';

-- 5.2 通知消息表
DROP TABLE IF EXISTS notification;
CREATE TABLE notification (
    id           BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '通知ID',
    reader_id    BIGINT          NOT NULL                    COMMENT '接收者读者ID',
    title        VARCHAR(200)    NOT NULL                    COMMENT '通知标题',
    content      TEXT            NOT NULL                    COMMENT '通知内容',
    type         VARCHAR(30)     NOT NULL                    COMMENT '类型(overdue_due逾期/即将到期/arrival到书/cancel超时取消/fine罚款/system系统公告)',
    related_type VARCHAR(30)     DEFAULT NULL                COMMENT '关联业务类型(borrow/reservation/fine)',
    related_id   BIGINT          DEFAULT NULL                COMMENT '关联业务ID',
    read_flag    TINYINT         DEFAULT 0                   COMMENT '是否已读(0未读/1已读)',
    read_time    DATETIME        DEFAULT NULL                COMMENT '阅读时间',
    create_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_reader_id (reader_id),
    INDEX idx_type (type),
    INDEX idx_read_flag (read_flag),
    INDEX idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='通知消息表';

-- 5.3 公告表
DROP TABLE IF EXISTS announcement;
CREATE TABLE announcement (
    id           BIGINT          AUTO_INCREMENT PRIMARY KEY  COMMENT '公告ID',
    title        VARCHAR(200)    NOT NULL                    COMMENT '公告标题',
    content      TEXT            NOT NULL                    COMMENT '公告内容(支持Markdown)',
    type         VARCHAR(20)     DEFAULT 'general'           COMMENT '公告类型(general一般/urgent紧急/notice通知)',
    target_roles VARCHAR(100)    DEFAULT 'all'               COMMENT '发布范围(all/reader/admin)',
    top_flag     TINYINT         DEFAULT 0                   COMMENT '是否置顶(0否/1是)',
    status       TINYINT         DEFAULT 0                   COMMENT '状态(0草稿/1已发布/2已下架)',
    publish_time DATETIME        DEFAULT NULL                COMMENT '发布时间',
    create_by    BIGINT          DEFAULT NULL                COMMENT '发布人ID',
    create_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time  DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_status (status),
    INDEX idx_publish_time (publish_time),
    INDEX idx_top_flag (top_flag)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='公告表';

-- 5.4 推荐图书表
DROP TABLE IF EXISTS book_recommendation;
CREATE TABLE book_recommendation (
    id          BIGINT  AUTO_INCREMENT PRIMARY KEY  COMMENT '推荐ID',
    book_info_id BIGINT NOT NULL                    COMMENT '图书ID',
    sort        INT     DEFAULT 0                   COMMENT '排序号',
    remark      VARCHAR(200) DEFAULT NULL           COMMENT '推荐语',
    create_by   BIGINT  DEFAULT NULL                COMMENT '创建人ID',
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_book_info (book_info_id),
    INDEX idx_sort (sort)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='推荐图书表';

-- ============================================================================
-- 6. 外键约束
-- ============================================================================

-- 6.1 用户相关
ALTER TABLE sys_user_role ADD CONSTRAINT fk_sur_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE;
ALTER TABLE sys_user_role ADD CONSTRAINT fk_sur_role FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE;

-- 6.2 角色菜单
ALTER TABLE sys_role_menu ADD CONSTRAINT fk_srm_role FOREIGN KEY (role_id) REFERENCES sys_role(id) ON DELETE CASCADE;
ALTER TABLE sys_role_menu ADD CONSTRAINT fk_srm_menu FOREIGN KEY (menu_id) REFERENCES sys_menu(id) ON DELETE CASCADE;

-- 6.3 读者相关
ALTER TABLE reader ADD CONSTRAINT fk_reader_user FOREIGN KEY (user_id) REFERENCES sys_user(id) ON DELETE CASCADE;
ALTER TABLE reader ADD CONSTRAINT fk_reader_type FOREIGN KEY (reader_type_id) REFERENCES reader_type(id) ON DELETE RESTRICT;

-- 6.4 图书相关
ALTER TABLE book_info ADD CONSTRAINT fk_book_publisher FOREIGN KEY (publisher_id) REFERENCES publisher(id) ON DELETE SET NULL;
ALTER TABLE book_info ADD CONSTRAINT fk_book_category FOREIGN KEY (category_id) REFERENCES category(id) ON DELETE SET NULL;
ALTER TABLE book_copy ADD CONSTRAINT fk_copy_book FOREIGN KEY (book_id) REFERENCES book_info(id) ON DELETE CASCADE;
ALTER TABLE book_copy ADD CONSTRAINT fk_copy_location FOREIGN KEY (location_id) REFERENCES location(id) ON DELETE SET NULL;

-- 6.5 流通相关
ALTER TABLE borrow_record ADD CONSTRAINT fk_borrow_reader FOREIGN KEY (reader_id) REFERENCES reader(id) ON DELETE RESTRICT;
ALTER TABLE borrow_record ADD CONSTRAINT fk_borrow_copy FOREIGN KEY (book_copy_id) REFERENCES book_copy(id) ON DELETE RESTRICT;
ALTER TABLE borrow_record ADD CONSTRAINT fk_borrow_book FOREIGN KEY (book_info_id) REFERENCES book_info(id) ON DELETE RESTRICT;
ALTER TABLE borrow_record ADD CONSTRAINT fk_borrow_operator FOREIGN KEY (operator_id) REFERENCES sys_user(id) ON DELETE SET NULL;

ALTER TABLE reservation ADD CONSTRAINT fk_reserve_reader FOREIGN KEY (reader_id) REFERENCES reader(id) ON DELETE RESTRICT;
ALTER TABLE reservation ADD CONSTRAINT fk_reserve_book FOREIGN KEY (book_info_id) REFERENCES book_info(id) ON DELETE RESTRICT;
ALTER TABLE reservation ADD CONSTRAINT fk_reserve_copy FOREIGN KEY (book_copy_id) REFERENCES book_copy(id) ON DELETE SET NULL;
ALTER TABLE reservation ADD CONSTRAINT fk_reserve_location FOREIGN KEY (pick_location_id) REFERENCES location(id) ON DELETE SET NULL;
ALTER TABLE reservation ADD CONSTRAINT fk_reserve_operator FOREIGN KEY (operator_id) REFERENCES sys_user(id) ON DELETE SET NULL;

ALTER TABLE fine_record ADD CONSTRAINT fk_fine_reader FOREIGN KEY (reader_id) REFERENCES reader(id) ON DELETE RESTRICT;
ALTER TABLE fine_record ADD CONSTRAINT fk_fine_borrow FOREIGN KEY (borrow_record_id) REFERENCES borrow_record(id) ON DELETE SET NULL;
ALTER TABLE fine_record ADD CONSTRAINT fk_fine_operator FOREIGN KEY (operator_id) REFERENCES sys_user(id) ON DELETE SET NULL;

-- 6.6 读者端功能
ALTER TABLE favorite ADD CONSTRAINT fk_fav_reader FOREIGN KEY (reader_id) REFERENCES reader(id) ON DELETE CASCADE;
ALTER TABLE favorite ADD CONSTRAINT fk_fav_book FOREIGN KEY (book_info_id) REFERENCES book_info(id) ON DELETE CASCADE;

ALTER TABLE notification ADD CONSTRAINT fk_notify_reader FOREIGN KEY (reader_id) REFERENCES reader(id) ON DELETE CASCADE;

ALTER TABLE announcement ADD CONSTRAINT fk_announce_create FOREIGN KEY (create_by) REFERENCES sys_user(id) ON DELETE SET NULL;

ALTER TABLE book_recommendation ADD CONSTRAINT fk_recommend_book FOREIGN KEY (book_info_id) REFERENCES book_info(id) ON DELETE CASCADE;


-- ============================================================================
-- 9. 旧库升级（可选）—— 全新安装无需执行
-- ============================================================================
-- 建表语句中 book_info 已包含 read_url 字段，新库无需任何操作。
-- 仅当从旧版本数据库升级、且 book_info 表缺少 read_url 字段时，
-- 取消下面一行注释后执行：
-- ALTER TABLE book_info ADD COLUMN read_url VARCHAR(500) DEFAULT NULL COMMENT '在线阅读链接' AFTER table_of_contents;

SET FOREIGN_KEY_CHECKS = 1;
