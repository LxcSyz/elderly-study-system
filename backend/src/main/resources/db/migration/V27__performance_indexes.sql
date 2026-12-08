-- V27: 为高频查询表补齐缺失索引（幂等执行，兼容已有库与新库）

DROP PROCEDURE IF EXISTS p_add_idx;
DELIMITER $$
CREATE PROCEDURE p_add_idx(IN t VARCHAR(64), IN idx VARCHAR(64), IN cols VARCHAR(255))
BEGIN
  IF EXISTS (SELECT 1 FROM information_schema.TABLES
             WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = t)
     AND NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                     WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = t AND INDEX_NAME = idx) THEN
    SET @s = CONCAT('ALTER TABLE `', t, '` ADD INDEX `', idx, '` (', cols, ')');
    PREPARE stmt FROM @s; EXECUTE stmt; DEALLOCATE PREPARE stmt;
  END IF;
END$$
DELIMITER ;

CALL p_add_idx('analysis_recommend', 'idx_rec_user_score', '`user_id`, `score`');
CALL p_add_idx('analysis_recommend_als', 'idx_rec_als_user_score', '`user_id`, `score`');
CALL p_add_idx('course_info', 'idx_course_status_cat', '`status`, `category_id`');
CALL p_add_idx('ai_question_record', 'idx_qa_user_time', '`user_id`, `create_time`');
CALL p_add_idx('reminder', 'idx_reminder_enabled_next', '`enabled`, `next_trigger_time`');
CALL p_add_idx('sys_role_menu', 'idx_role_menu_role', '`role_id`');

DROP PROCEDURE IF EXISTS p_add_idx;
