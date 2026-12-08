-- V26: 为 V25 新增的 6 门纯图文课程（id 22-27）补充本地 SVG 封面
-- 封面文件位于 uploads/images/course-22.svg ~ course-27.svg，自包含、离线可用

UPDATE `course_info` SET `cover` = '/uploads/images/course-22.svg'
WHERE `id` = 22 AND (`cover` IS NULL OR `cover` = '');

UPDATE `course_info` SET `cover` = '/uploads/images/course-23.svg'
WHERE `id` = 23 AND (`cover` IS NULL OR `cover` = '');

UPDATE `course_info` SET `cover` = '/uploads/images/course-24.svg'
WHERE `id` = 24 AND (`cover` IS NULL OR `cover` = '');

UPDATE `course_info` SET `cover` = '/uploads/images/course-25.svg'
WHERE `id` = 25 AND (`cover` IS NULL OR `cover` = '');

UPDATE `course_info` SET `cover` = '/uploads/images/course-26.svg'
WHERE `id` = 26 AND (`cover` IS NULL OR `cover` = '');

UPDATE `course_info` SET `cover` = '/uploads/images/course-27.svg'
WHERE `id` = 27 AND (`cover` IS NULL OR `cover` = '');
