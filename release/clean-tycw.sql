-- 通用财务：清除芋道痕迹（可重复执行）
UPDATE system_users SET nickname='管理员', email='', mobile='' WHERE id=1;
-- 芋道自带的演示用户全部停用并逻辑删除，只保留 admin
UPDATE system_users SET status=1, deleted=1 WHERE id<>1 AND deleted=0;
UPDATE system_dept SET name='通用财务' WHERE id=100;
UPDATE system_dept SET name=REPLACE(name,'芋道','公司') WHERE name LIKE '%芋道%';
UPDATE system_tenant SET contact_name='管理员', contact_mobile='', websites='localhost,127.0.0.1' WHERE id=1;
-- 其他演示租户逻辑删除
UPDATE system_tenant SET deleted=1 WHERE id<>1 AND deleted=0;
-- 作者动态、开发文档菜单停用
UPDATE system_menu SET status=1 WHERE id IN (194,347,348);
UPDATE system_notice SET deleted=1 WHERE title LIKE '%芋道%' OR content LIKE '%芋道%';
UPDATE infra_config SET value=REPLACE(value,'芋道','通用财务') WHERE value LIKE '%芋道%';
UPDATE system_post SET name=REPLACE(name,'芋道','公司') WHERE name LIKE '%芋道%';
SELECT id,username,nickname FROM system_users WHERE deleted=0;
SELECT id,name,contact_name,websites FROM system_tenant WHERE deleted=0;
UPDATE system_users SET avatar='' WHERE avatar LIKE '%iocoder%';
