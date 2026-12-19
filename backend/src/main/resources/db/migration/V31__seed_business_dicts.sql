-- V31: 补齐贴合系统真实业务的 6 组基础数据字典（幂等写入）

-- 1. 字典类型
INSERT INTO `sys_dict` (`dict_code`, `dict_name`, `status`, `remark`)
SELECT 'faq_category', '问答分类', 1, '审核问答库（FAQ）分类枚举'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'faq_category');

INSERT INTO `sys_dict` (`dict_code`, `dict_name`, `status`, `remark`)
SELECT 'companion_scene', '陪伴话术场景', 1, 'AI 陪伴话术与学习提醒场景'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'companion_scene');

INSERT INTO `sys_dict` (`dict_code`, `dict_name`, `status`, `remark`)
SELECT 'point_type', '积分变动类型', 1, '学员积分获取与消耗来源'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'point_type');

INSERT INTO `sys_dict` (`dict_code`, `dict_name`, `status`, `remark`)
SELECT 'tts_voice', '语音朗读音色', 1, '老人端听全文与点读支持音色'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'tts_voice');

INSERT INTO `sys_dict` (`dict_code`, `dict_name`, `status`, `remark`)
SELECT 'course_status', '课程状态', 1, '课程上架与下架状态'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'course_status');

INSERT INTO `sys_dict` (`dict_code`, `dict_name`, `status`, `remark`)
SELECT 'user_role', '系统角色', 1, '平台账号角色标识'
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict` WHERE `dict_code` = 'user_role');

-- 2. 字典项：faq_category
INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'faq_category', '手机操作', '手机操作', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'faq_category' AND `item_value` = '手机操作');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'faq_category', '反诈安全', '反诈安全', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'faq_category' AND `item_value` = '反诈安全');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'faq_category', '便民生活', '便民生活', 3, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'faq_category' AND `item_value` = '便民生活');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'faq_category', '其他', '其他', 4, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'faq_category' AND `item_value` = '其他');

-- 3. 字典项：companion_scene
INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'companion_scene', '早安问候', 'MORNING', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'companion_scene' AND `item_value` = 'MORNING');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'companion_scene', '晚安问候', 'NIGHT', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'companion_scene' AND `item_value` = 'NIGHT');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'companion_scene', '学习鼓励', 'STUDY', 3, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'companion_scene' AND `item_value` = 'STUDY');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'companion_scene', '健康提醒', 'HEALTH', 4, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'companion_scene' AND `item_value` = 'HEALTH');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'companion_scene', '答题表扬', 'QUIZ', 5, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'companion_scene' AND `item_value` = 'QUIZ');

-- 4. 字典项：point_type
INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'point_type', '每日打卡', 'CHECKIN', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'point_type' AND `item_value` = 'CHECKIN');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'point_type', '完成课程', 'STUDY', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'point_type' AND `item_value` = 'STUDY');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'point_type', '课后答题', 'QUIZ', 3, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'point_type' AND `item_value` = 'QUIZ');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'point_type', 'AI 问答', 'AI_CHAT', 4, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'point_type' AND `item_value` = 'AI_CHAT');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'point_type', '奖品兑换', 'EXCHANGE', 5, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'point_type' AND `item_value` = 'EXCHANGE');

-- 5. 字典项：tts_voice
INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'tts_voice', '温柔女声', 'default', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'tts_voice' AND `item_value` = 'default');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'tts_voice', '沉稳男声', 'male', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'tts_voice' AND `item_value` = 'male');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'tts_voice', '四川话', 'sichuan', 3, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'tts_voice' AND `item_value` = 'sichuan');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'tts_voice', '粤语', 'cantonese', 4, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'tts_voice' AND `item_value` = 'cantonese');

-- 6. 字典项：course_status
INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'course_status', '已上架', '1', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'course_status' AND `item_value` = '1');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'course_status', '已下架', '0', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'course_status' AND `item_value` = '0');

-- 7. 字典项：user_role
INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'user_role', '老年学员', 'elderly', 1, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'user_role' AND `item_value` = 'elderly');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'user_role', '课程管理员', 'course_manager', 2, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'user_role' AND `item_value` = 'course_manager');

INSERT INTO `sys_dict_item` (`dict_code`, `item_text`, `item_value`, `sort`, `status`)
SELECT 'user_role', '系统管理员', 'admin', 3, 1
WHERE NOT EXISTS (SELECT 1 FROM `sys_dict_item` WHERE `dict_code` = 'user_role' AND `item_value` = 'admin');
