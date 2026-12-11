-- 通用财务：生成干净安装包数据（在导出的副本库上执行，不要在正在使用的库上执行）
-- 保留：菜单、字典、系统参数、科目模板、报表模板、admin 账号
-- 清空：所有 fms_ / erp_ 业务数据（在脚本外用 TRUNCATE 处理）、日志、演示用户/部门/角色/租户
DELETE FROM system_users WHERE id<>1;
UPDATE system_users SET dept_id=100, post_ids='[]', login_ip='', login_date=NULL, remark=NULL WHERE id=1;
DELETE FROM system_user_role WHERE user_id<>1 OR role_id<>1;
DELETE FROM system_user_post;
DELETE FROM system_role WHERE id NOT IN (1,2);
DELETE FROM system_role_menu WHERE role_id NOT IN (1,2);
DELETE FROM system_role_menu WHERE tenant_id<>1;
DELETE FROM system_dept WHERE id<>100;
UPDATE system_dept SET name='通用财务', leader_user_id=1, phone='', email='' WHERE id=100;
DELETE FROM system_post;
DELETE FROM system_tenant WHERE id<>1;
DELETE FROM system_notice;
DELETE FROM system_social_client;
DELETE FROM system_social_user;
DELETE FROM system_social_user_bind;
DELETE FROM system_mail_account;
DELETE FROM system_mail_template;
DELETE FROM system_sms_channel;
DELETE FROM system_sms_template;
