-- EDD-UMR：预约试驾模板改为展示门店/车系名称与时段展示（MKT-CRM-DSN-CR-001）
-- 说明：
--   V4 模板使用门店/车系/时段编码，用户可读性差；
--   本脚本将 3 个 MC 模板变量调整为 dealershipName/seriesName/slotTime，
--   与 MKT-CRM 通知 params 保持一致；不修改 V4 历史迁移，可重复执行。

UPDATE tb_msg_template
SET msg_content = '您已提交试驾预约，预约单号：{{appointmentNo}}，门店：{{dealershipName}}，车系：{{seriesName}}，试驾日期：{{testDriveDate}}，时段：{{slotTime}}。请等待门店确认。',
    msg_config  = '{"params":["appointmentNo","dealershipName","seriesName","testDriveDate","slotTime"]}',
    description = 'MKT-CRM-DSN-CR-001 种子（名称/时段展示）',
    modify_time = CURRENT_TIMESTAMP
WHERE code = 'CRM_TEST_DRIVE_SUBMITTED' AND type = 'MC';

UPDATE tb_msg_template
SET msg_content = '您的试驾预约（{{appointmentNo}}）已确认，门店：{{dealershipName}}，车系：{{seriesName}}，试驾日期：{{testDriveDate}}，时段：{{slotTime}}。请按时到店。',
    msg_config  = '{"params":["appointmentNo","dealershipName","seriesName","testDriveDate","slotTime"]}',
    description = 'MKT-CRM-DSN-CR-001 种子（名称/时段展示）',
    modify_time = CURRENT_TIMESTAMP
WHERE code = 'CRM_TEST_DRIVE_CONFIRMED' AND type = 'MC';

UPDATE tb_msg_template
SET msg_content = '提醒：您预约的试驾（{{appointmentNo}}）将于 {{testDriveDate}} {{slotTime}} 进行，门店：{{dealershipName}}，车系：{{seriesName}}。请准时到店。',
    msg_config  = '{"params":["appointmentNo","dealershipName","seriesName","testDriveDate","slotTime"]}',
    description = 'MKT-CRM-DSN-CR-001 种子（名称/时段展示）',
    modify_time = CURRENT_TIMESTAMP
WHERE code = 'CRM_TEST_DRIVE_REMINDER' AND type = 'MC';
