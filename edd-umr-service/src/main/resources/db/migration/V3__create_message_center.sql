-- EDD-UMR-DSN-CR-004 / V3：消息中心
-- 时间列统一 DATETIME(3)，应用固定 UTC；表内无 pushToken、VIN 明文或通道凭据列。
CREATE TABLE IF NOT EXISTS tb_message_category
(
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    code        VARCHAR(32)  NOT NULL COMMENT '分类代码(创建后不可改)',
    name        VARCHAR(64)  NOT NULL COMMENT '分类名称',
    sort        INT          NOT NULL DEFAULT 0 COMMENT '排序(小在前)',
    description VARCHAR(255)          DEFAULT NULL COMMENT '备注',
    row_version INT                   DEFAULT 1 COMMENT '记录版本',
    row_valid   TINYINT               DEFAULT 1 COMMENT '是否有效',
    create_time DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间(UTC)',
    create_by   VARCHAR(64)           DEFAULT NULL COMMENT '创建者',
    modify_time DATETIME(3)  NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '修改时间(UTC)',
    modify_by   VARCHAR(64)           DEFAULT NULL COMMENT '修改者',
    PRIMARY KEY (id),
    UNIQUE KEY uk_message_category_code (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='消息中心分类';

CREATE TABLE IF NOT EXISTS tb_message
(
    id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '主键',
    category_code      VARCHAR(32)   NOT NULL COMMENT '分类代码',
    title              VARCHAR(128)  NOT NULL COMMENT '标题(渲染后)',
    content            VARCHAR(2000) NOT NULL COMMENT '正文(渲染后,纯文本/受限换行)',
    template_code      VARCHAR(50)   NOT NULL COMMENT '来源 MC 模板',
    source             VARCHAR(16)   NOT NULL COMMENT '来源 API/MPT',
    target_type        VARCHAR(8)    NOT NULL COMMENT 'ALL/LIST',
    target_account_ids JSON                   DEFAULT NULL COMMENT 'target_type=LIST 时的账号数组;ALL 为 NULL',
    deep_link          VARCHAR(512)           DEFAULT NULL COMMENT '跳转链接(白名单前缀)',
    biz_params         JSON                   DEFAULT NULL COMMENT '业务跳转参数(白名单键,不含敏感值)',
    biz_key            VARCHAR(64)            DEFAULT NULL COMMENT '调用方业务键(幂等)',
    message_state      VARCHAR(16)   NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PUBLISHED/REVOKED',
    publish_time       DATETIME(3)            DEFAULT NULL COMMENT '发布时间(UTC)',
    revoke_time        DATETIME(3)            DEFAULT NULL COMMENT '撤回时间(UTC)',
    expire_time        DATETIME(3)   NOT NULL COMMENT '过期时间(UTC)',
    push_enabled       TINYINT       NOT NULL DEFAULT 0 COMMENT '是否触发推送',
    push_template_code VARCHAR(50)            DEFAULT NULL COMMENT '推送模板(type=MP)',
    row_version        INT                    DEFAULT 1 COMMENT '记录版本',
    row_valid          TINYINT                 DEFAULT 1 COMMENT '记录是否有效',
    create_time        DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间(UTC)',
    create_by          VARCHAR(64)            DEFAULT NULL COMMENT '创建者',
    modify_time        DATETIME(3)   NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '修改时间(UTC)',
    modify_by          VARCHAR(64)            DEFAULT NULL COMMENT '修改者',
    PRIMARY KEY (id),
    KEY idx_message_state_publish (message_state, publish_time),
    KEY idx_message_expire (expire_time),
    KEY idx_message_category (category_code),
    KEY idx_message_biz (biz_key, template_code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='消息中心消息主体';

CREATE TABLE IF NOT EXISTS tb_message_recipient
(
    id             BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    message_id     BIGINT      NOT NULL COMMENT '消息主体 id',
    account_id     VARCHAR(64) NOT NULL COMMENT '收件账号(CIAM userId)',
    read_time      DATETIME(3)          DEFAULT NULL COMMENT '已读时间(UTC)',
    push_record_id BIGINT               DEFAULT NULL COMMENT '关联 tb_push_record.id(未推送为 NULL)',
    row_version    INT                  DEFAULT 1 COMMENT '记录版本',
    row_valid      TINYINT              DEFAULT 1 COMMENT '0=用户删除',
    create_time    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间(UTC)',
    modify_time    DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '修改时间(UTC)',
    PRIMARY KEY (id),
    UNIQUE KEY uk_message_recipient (message_id, account_id),
    KEY idx_recipient_account (account_id, row_valid, read_time),
    KEY idx_recipient_push (push_record_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='消息中心收件箱(账号维度状态)';

CREATE TABLE IF NOT EXISTS tb_message_recipient_watermark
(
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    account_id  VARCHAR(64) NOT NULL COMMENT '账号(CIAM userId)',
    watermark   DATETIME(3) NOT NULL DEFAULT '1970-01-01 00:00:00.000' COMMENT '已物化的最大 publish_time(UTC)',
    row_version INT                  DEFAULT 1 COMMENT '记录版本',
    create_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间(UTC)',
    modify_time DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '修改时间(UTC)',
    PRIMARY KEY (id),
    UNIQUE KEY uk_message_watermark_account (account_id)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='全员公告物化水位';

-- 默认分类（不覆盖既有内容）
INSERT INTO tb_message_category (code, name, sort, description, row_version, row_valid)
VALUES ('VEHICLE', '车辆通知', 10, 'EDD-UMR-DSN-CR-004 种子', 1, 1),
       ('SYSTEM', '系统通知', 20, 'EDD-UMR-DSN-CR-004 种子', 1, 1),
       ('ANNOUNCEMENT', '服务公告', 30, 'EDD-UMR-DSN-CR-004 种子', 1, 1)
ON DUPLICATE KEY UPDATE id = id;

-- 消息中心提醒推送模板（type=MP，供可选推送复用冻结契约链路）
INSERT INTO tb_msg_template (name, code, type, msg_title, msg_content, msg_config, description, row_version, row_valid)
VALUES ('消息中心提醒', 'MESSAGE_CENTER_NOTIFY', 'MP', '您有一条新消息', '打开应用查看详情',
        '{"isNotification":true,"isMessage":true}', 'EDD-UMR-DSN-CR-004 种子', 1, 1)
ON DUPLICATE KEY UPDATE id = id;

-- MC 示例模板（供业务服务参考，非强制）
INSERT INTO tb_msg_template (name, code, type, msg_title, msg_content, msg_config, description, row_version, row_valid)
VALUES ('远程操作结果站内信', 'MC_REMOTE_OPERATION_RESULT', 'MC', '远程操作结果通知',
        '您的车辆{{operationName}}操作结果：{{state}}，时间：{{occurredAt}}。',
        '{"params":["operationName","state","occurredAt"]}', 'EDD-UMR-DSN-CR-004 种子', 1, 1)
ON DUPLICATE KEY UPDATE id = id;
