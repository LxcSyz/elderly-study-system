-- V28: 新增课程课后互动选择题表 course_quiz（支持管理员增删改查与语音解析）

CREATE TABLE IF NOT EXISTS `course_quiz` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `course_id`      BIGINT       NOT NULL                COMMENT '关联课程ID（course_info.id）',
  `question`       VARCHAR(500) NOT NULL                COMMENT '题干',
  `option_a`       VARCHAR(255) NOT NULL                COMMENT '选项A',
  `option_b`       VARCHAR(255) NOT NULL                COMMENT '选项B',
  `option_c`       VARCHAR(255) DEFAULT NULL            COMMENT '选项C（可选）',
  `option_d`       VARCHAR(255) DEFAULT NULL            COMMENT '选项D（可选）',
  `correct_option` VARCHAR(4)   NOT NULL                COMMENT '正确选项 A/B/C/D',
  `explanation`    VARCHAR(600) DEFAULT NULL            COMMENT '答案解析（支持语音朗读）',
  `sort_order`     INT          NOT NULL DEFAULT 1      COMMENT '排序号（升序）',
  `create_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `update_time`    DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_quiz_course` (`course_id`, `sort_order`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_general_ci COMMENT='课程课后互动选择题';

-- 为核心高频课程预置适老化互动选择题（仅在空表时初始化）
INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 1, '在手机上办理养老金资格认证，以下哪种做法是对的？',
       '通过“电子社保卡”或当地人社官方小程序免费认证',
       '点击陌生短信里的网址链接进去认证',
       '按陌生电话要求先交 50 元认证手续费',
       'A', '养老金资格认证全程免费，请认准电子社保卡或当地人社官方小程序，绝不点击陌生链接或转账。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 1);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 1, '做人脸识别认证时，怎么做最容易一次通过？',
       '戴着墨镜和帽子在暗处操作',
       '在光线明亮处正对镜头，跟着语音提示慢慢眨眼或点头',
       '不停快速晃动手机',
       'B', '光线充足、摘下墨镜帽子、正对屏幕按语音提示缓慢做动作，最容易一次认证成功。', 2
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 1 AND `sort_order` = 2);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 2, '领到医保电子凭证（医保码）后，正确的做法是？',
       '截图发到微信群里保存',
       '看病买药时当面打开动态二维码给窗口扫码',
       '收到“医保卡停用”短信时点击里面链接解冻',
       'B', '医保码是动态刷新的，只需在正规医院或药店当面展示，切勿截图外传，更不要点陌生短信链接。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 2);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 3, '想在微信里给家人打视频电话，应该在聊天窗口点哪里？',
       '点右下角“＋”，再选“视频通话”',
       '点左上角返回箭头',
       '把手机重启一次',
       'A', '打开家人聊天窗口后，轻点右下角“＋”号，在展开菜单中选择“视频通话”即可呼叫。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 3);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 3, '陌生人打来视频电话，让您打开“屏幕共享”或出示付款码，该怎么办？',
       '照对方说的打开屏幕共享',
       '立刻挂断电话，并联系家人核实',
       '先转一点钱试试看',
       'B', '任何陌生人要求视频转账、展示付款码或开启屏幕共享都是典型诈骗，请直接挂断并问家人。', 2
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 3 AND `sort_order` = 2);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 4, '把手机来电铃声调大了，为什么看视频声音还是很小？',
       '手机坏了需要换新机',
       '铃声音量和媒体音量是分开调节的，需要单独调高媒体音量',
       '字体太大把声音挡住了',
       'B', '手机的“铃声音量”和“媒体音量”各自独立，看视频、听朗读时需要调高的是“媒体音量”。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 4);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 5, '接到自称“公安局”的陌生电话，说您涉嫌违法要把存款转进“安全账户”，应该怎么办？',
       '赶紧按对方指示转账自证清白',
       '直接挂断电话，告知子女或拨打 96110 核实',
       '把银行卡密码和短信验证码报给对方',
       'B', '公检法机关绝没有所谓的“安全账户”，更不会在电话里要求转账，遇到此类来电直接挂断！', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 5);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 6, '手机网上预约挂号后，如果临时有事去不了医院，应该怎么做？',
       '不用管它，直接不去就行',
       '提前在公众号或小程序里点击“取消预约”退号',
       '找门口黄牛帮忙卖掉',
       'B', '临时不能就诊请提前在手机上取消预约，既方便他人挂号，也能避免爽约影响下次预约。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 6);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 9, '出门买菜用微信扫码付款时，哪一步最关键？',
       '扫完直接闭眼输密码',
       '核对收款方名称和金额小数点无误后再确认付款',
       '把付款码截图发给陌生摊主',
       'B', '付款前一定要核对摊主名字和金额（尤其看清小数点），付款码绝不能截图发给他人。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 9);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 11, '接到陌生电话说“您的微信百万保障到期了，不关闭每月扣费 800 元”，真相是？',
       '这是常见诈骗套路！微信百万保障永久免费，直接挂断',
       '赶紧按对方指引下载会议软件取消',
       '先把银行卡里的钱转到对方账户避险',
       'A', '微信“百万保障”是平台自带的免费保障，永远不会到期自动扣费，凡以此为由联系您的都是骗子。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 11);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 15, '在手机上缴水电燃气费，输完户号后最应该先做什么？',
       '直接点立即付款',
       '先核对显示的户名、家庭地址和金额是否与自家一致',
       '多连续点几次付款按钮',
       'B', '一定要核对户名、住址和金额无误后再付款，防止替别人缴了费；处理中也不要重复点付款。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 15);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 16, '用手机叫了网约车，车到面前后上车前一定要先核对什么？',
       '核对车牌号与手机订单上是否完全一致',
       '只要是停在路边的车直接拉门就上',
       '先私下给司机转现金',
       'A', '上车前务必核对车牌号与订单一致，拒绝私下加价，还可以把行程一键分享给子女更安心。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 16);
