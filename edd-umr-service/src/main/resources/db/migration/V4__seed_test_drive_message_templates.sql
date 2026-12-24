-- EDD-UMR：MKT-CRM 预约试驾通知分类与站内信模板种子（MKT-CRM-DSN-CR-001）
-- 说明：
--   1) 新增消息中心分类 TEST_DRIVE（试驾通知）；
--   2) 新增 3 个 type=MC 的站内信模板（提交成功/已确认/试驾前提醒），
--      模板变量声明 params 为 appointmentNo/dealershipCode/seriesCode/testDriveDate/slotCode；
--   3) 可选推送复用既有 type=MP 模板 MESSAGE_CENTER_NOTIFY（本脚本不新增推送模板）；
--   4) 全部 INSERT ... ON DUPLICATE KEY UPDATE id=id，不覆盖既有内容，可重复执行。

INSERT INTO tb_message_category (code, name, sort, description, row_version, row_valid)
VALUES ('TEST_DRIVE', '试驾通知', 40, 'MKT-CRM-DSN-CR-001 预约试驾通知', 1, 1)
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO tb_msg_template (name, code, type, msg_title, msg_content, msg_config, description, row_version, row_valid)
VALUES
  ('试驾预约提交成功', 'CRM_TEST_DRIVE_SUBMITTED', 'MC', '试驾预约已提交',
   '您已提交试驾预约，预约单号：{{appointmentNo}}，门店：{{dealershipCode}}，车系：{{seriesCode}}，试驾日期：{{testDriveDate}}，时段：{{slotCode}}。请等待门店确认。',
   '{"params":["appointmentNo","dealershipCode","seriesCode","testDriveDate","slotCode"]}',
   'MKT-CRM-DSN-CR-001 种子', 1, 1),
  ('试驾预约已确认', 'CRM_TEST_DRIVE_CONFIRMED', 'MC', '试驾预约已确认',
   '您的试驾预约（{{appointmentNo}}）已确认，门店：{{dealershipCode}}，车系：{{seriesCode}}，试驾日期：{{testDriveDate}}，时段：{{slotCode}}。请按时到店。',
   '{"params":["appointmentNo","dealershipCode","seriesCode","testDriveDate","slotCode"]}',
   'MKT-CRM-DSN-CR-001 种子', 1, 1),
  ('试驾前提醒', 'CRM_TEST_DRIVE_REMINDER', 'MC', '试驾前提醒',
   '提醒：您预约的试驾（{{appointmentNo}}）将于 {{testDriveDate}} {{slotCode}} 时段进行，门店：{{dealershipCode}}，车系：{{seriesCode}}。请准时到店。',
   '{"params":["appointmentNo","dealershipCode","seriesCode","testDriveDate","slotCode"]}',
   'MKT-CRM-DSN-CR-001 种子', 1, 1)
ON DUPLICATE KEY UPDATE id = id;
