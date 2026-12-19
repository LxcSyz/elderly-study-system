-- V30: 为其余 13 门现有课程补全适老化课后互动选择题（8,10,12,13,14,18,19,20,21,22,23,25,26），幂等写入

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 8, '申领电子社保卡时，以下哪种渠道才是安全正规的？',
       '通过微信/支付宝里的“电子社保卡”官方小程序或“掌上12333”App',
       '点击陌生人发来的“社保卡升级”网址链接',
       '把身份证照片和银行卡密码发给陌生客服代办',
       'A', '申领电子社保卡请认准官方小程序或“掌上12333”App，全程免费，切勿点击陌生链接或泄露密码。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 8);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 10, '用手机拍完照片后想发给子女看，在哪里能找到刚拍好的照片？',
       '打开手机里的“相册”或“图库”就能看到',
       '必须把手机重启才会出现',
       '只能去照相馆才能导出来',
       'A', '拍完照片后会自动保存在手机“相册”（有的手机叫“图库”）中，打开即可浏览、放大或分享给家人。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 10);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 12, '小区门口免费领鸡蛋讲座，推销“包治百病”的高价保健品，应该怎么做？',
       '趁打折赶紧花几千元买几盒囤着',
       '保持警惕不轻信、不掏钱，生病去正规医院看医生',
       '把家里的存款密码告诉推销员帮忙下单',
       'B', '保健品不是药品，不能替代正规治疗；凡是借免费领礼品、夸大疗效催着掏钱的，都要果断拒绝并多和家人商量。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 12);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 13, '在微信群看到“不转发就会倒霉”或“惊天秘闻马上删除”的消息，正确的做法是？',
       '宁可信其有，立刻转发到所有亲友群',
       '不轻信、不转发，先看权威媒体报道或问问子女核实',
       '按文章要求点开链接填写手机号领奖',
       'B', '标题夸张、催促立刻转发的多半是网络谣言或引流骗局，做到不信谣、不传谣，核实权威来源最稳妥。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 13);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 14, '网上有人说“动动手指点赞刷单，日赚几百元”，先返小额佣金再让您垫大额本金，这是什么？',
       '稳赚不赔的居家兼职好机会',
       '典型的刷单返利诈骗，垫进去的钱会被骗走',
       '正规电商平台发的福利补贴',
       'B', '刷单本身违法，所有“先垫付再返现”的刷单任务都是诈骗，先给小甜头就是为了骗您投大钱，千万别参与。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 14);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 18, '中老年人晨练散步或打太极，以下哪种习惯更安全健康？',
       '天没亮就空腹剧烈运动出一身大汗',
       '先做好热身、穿防滑舒适的运动鞋，量力而行、循序渐进',
       '膝盖疼也咬牙坚持深蹲一小时',
       'B', '晨练要避开过冷或空气差时段，先热身、穿防滑鞋，根据身体状态适度锻炼，出现头晕胸闷或关节痛应立即休息。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 18);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 19, '老年人日常三餐饮食安排，以下哪种说法更科学？',
       '为了省事顿顿吃咸菜配稀饭',
       '荤素搭配、清淡少盐少油，每天适量摄入优质蛋白和蔬果',
       '隔夜凉菜不加热直接吃没关系',
       'B', '中老年饮食讲究营养均衡、少盐少油少糖，适当吃鱼蛋奶豆制品和新鲜蔬菜，剩菜一定要彻底加热，变质食物果断倒掉。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 19);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 20, '用手机刷短视频或看戏曲时，以下哪种做法既护眼又安全？',
       '关灯摸黑躺着连续看三四个小时',
       '开着室内灯、调好适中亮度，看半小时休息一下眼睛，不轻信直播间夸大带货',
       '看到陌生弹窗领现金就立刻点进去填银行卡号',
       'B', '看视频要保持光线充足、定时休息保护视力，同时警惕直播间虚假宣传和诱导充值，遇到要填密码验证码的弹窗直接关闭。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 20);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 21, '晚上想听评书或新闻助眠，担心听着听着睡着了一直响到天亮，可以用什么功能？',
       '把手机放进被窝里捂着声音',
       '设置软件里的“定时关闭”（如 30 分钟后自动停止播放）',
       '只能硬撑着不睡觉等它播完',
       'B', '绝大多数听书和新闻软件都支持“定时关闭”，设好 15 或 30 分钟后自动停播，既省电又不影响睡眠。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 21);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 22, '给每天按时吃降压药设置手机闹钟时，哪一项一定要记得勾选？',
       '把“重复”设为“每天”，并写上标签“记得吃药”',
       '把闹钟音量调成静音',
       '设完闹钟后顺手把开关关掉',
       'A', '设置用药提醒闹钟时，记得勾选“每天重复”并写清楚药名标签，同时保持响铃开启，这样每天到点就会准时提醒。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 22);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 23, '出门走散想把自己的位置发给家人，在微信聊天窗口点右下角“＋”后应该选什么？',
       '选择“位置”，再点“发送位置”或“共享实时位置”',
       '选择“转账”发 1 元钱',
       '把手机关机等家人找过来',
       'A', '在微信聊天窗口点右下角“＋”→“位置”，即可把当前定位发给家人，或者开启“共享实时位置”方便家人精准汇合。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 23);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 25, '关于老年人日常喝水，以下哪种做法更合适？',
       '等非常口渴时再一口气喝一大壶冰水',
       '少量多次喝温开水，晨起和白天均匀补充，睡前少喝以免起夜',
       '用浓茶和含糖饮料完全代替白开水',
       'B', '老年人对口渴感知较弱，建议白天少量多次饮用温开水，避免猛灌冰水，睡前适量减少饮水以免频繁起夜影响休息。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 25);

INSERT INTO `course_quiz` (`course_id`, `question`, `option_a`, `option_b`, `option_c`, `correct_option`, `explanation`, `sort_order`)
SELECT 26, '手机刚装了一个不常用的小软件，一打开就索要“通讯录、短信、定位”全部权限，该怎么选？',
       '不管三七二十一全点“始终允许”',
       '按需授权，非必要权限选择“拒绝”或“仅使用期间允许”',
       '把手机密码也一并告诉这个软件',
       'B', '保护手机隐私要坚持“最小必要原则”，与软件功能无关的通讯录、短信、位置权限一律拒绝，必要权限也优先选“仅使用期间允许”。', 1
WHERE NOT EXISTS (SELECT 1 FROM `course_quiz` WHERE `course_id` = 26);

-- 清理数据字典中残留的“政务消息”字典项
DELETE FROM `sys_dict_item` WHERE `item_value` = 'GOV' OR `item_text` LIKE '%政务%';
