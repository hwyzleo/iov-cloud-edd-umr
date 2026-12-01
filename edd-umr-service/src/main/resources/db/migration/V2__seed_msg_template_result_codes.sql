-- EDD-UMR-DSN-CR-002 / V2：消息模板基线表 + 远控结果模板种子
-- 空库自举：先确保 tb_msg_template 存在（既有环境该语句为 no-op），再幂等插入种子。
CREATE TABLE IF NOT EXISTS tb_msg_template
(
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    name        VARCHAR(255) NOT NULL COMMENT '模板名称',
    code        VARCHAR(50)  NOT NULL COMMENT '模板代码',
    type        VARCHAR(50)  NOT NULL COMMENT '模板类型',
    msg_title   VARCHAR(255) NOT NULL COMMENT '消息标题',
    msg_content VARCHAR(4000)         DEFAULT NULL COMMENT '消息内容',
    msg_config  JSON                  DEFAULT NULL COMMENT '消息设置',
    description VARCHAR(255)          DEFAULT NULL COMMENT '备注',
    create_time TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    create_by   VARCHAR(64)           DEFAULT NULL COMMENT '创建者',
    modify_time TIMESTAMP    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '修改时间',
    modify_by   VARCHAR(64)           DEFAULT NULL COMMENT '修改者',
    row_version INT                   DEFAULT 1 COMMENT '记录版本',
    row_valid   TINYINT               DEFAULT 1 COMMENT '记录是否有效',
    PRIMARY KEY (id),
    UNIQUE KEY (code)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4 COMMENT ='消息模板表';

-- 使用 INSERT ... ON DUPLICATE KEY UPDATE id=id，不覆盖已有同名模板内容。
INSERT INTO tb_msg_template (name, code, type, msg_title, msg_content, msg_config, description, row_version, row_valid)
VALUES
  ('远控结果-成功', 'REMOTE_OPERATION_SUCCEEDED', 'MP', '远程操作已完成', '您的车辆远程操作已执行成功。',
   '{"isNotification":true,"isMessage":true}', 'EDD-UMR-DSN-CR-002 种子', 1, 1),
  ('远控结果-部分完成', 'REMOTE_OPERATION_PARTIAL', 'MP', '远程操作部分完成', '部分操作项未执行成功，请打开应用查看车辆状态或重新发起。',
   '{"isNotification":true,"isMessage":true}', 'EDD-UMR-DSN-CR-002 种子', 1, 1),
  ('远控结果-失败', 'REMOTE_OPERATION_FAILED', 'MP', '远程操作失败', '远程操作未能执行成功，请稍后在应用内重新发起。',
   '{"isNotification":true,"isMessage":true}', 'EDD-UMR-DSN-CR-002 种子', 1, 1),
  ('远控结果-超时', 'REMOTE_OPERATION_TIMED_OUT', 'MP', '远程操作超时', '远程操作执行超时，请打开应用确认车辆状态后再操作。',
   '{"isNotification":true,"isMessage":true}', 'EDD-UMR-DSN-CR-002 种子', 1, 1)
ON DUPLICATE KEY UPDATE id = id;
