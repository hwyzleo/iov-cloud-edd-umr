-- EDD-UMR-DSN-CR-002 / V2：远控结果模板种子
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
