-- 移除政务服务与政务管理模块的数据表、菜单及关联文案（保留历史迁移校验和不变）
DROP TABLE IF EXISTS gov_service;
DROP TABLE IF EXISTS gov_policy;

DELETE FROM sys_menu WHERE path = '/admin/gov' OR menu_name LIKE '%政务%';
DELETE FROM sys_role_menu WHERE menu_id NOT IN (SELECT id FROM sys_menu);

UPDATE announcement SET ann_type = 'SYSTEM' WHERE ann_type = 'GOV';
UPDATE user_message SET msg_type = 'SYSTEM' WHERE msg_type = 'GOV';
UPDATE faq_qa SET category = '便民生活' WHERE category = '政务办事';
UPDATE course_category SET category_name = '便民办事' WHERE category_name = '政务办事';
