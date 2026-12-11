UPDATE system_users SET nickname=CONCAT('用户',id), email='', remark=NULL, avatar='' WHERE id<>1 AND (nickname LIKE '%芋道%' OR nickname LIKE '%芋艿%' OR email LIKE '%iocoder%' OR avatar LIKE '%iocoder%');
UPDATE system_tenant SET contact_name='管理员', websites='' WHERE id<>1 AND (contact_name LIKE '%芋道%' OR websites LIKE '%iocoder%');
UPDATE system_notice SET deleted=1, title='系统通知', content='' WHERE title LIKE '%芋道%' OR content LIKE '%iocoder%';
UPDATE system_menu SET deleted=1, status=1, path='' WHERE id IN (194,347,348); 
