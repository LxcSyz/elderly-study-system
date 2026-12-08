package com.elderly.service.impl;

import com.elderly.common.BizException;
import com.elderly.config.DeepSeekConfig;
import com.elderly.dto.ChatReply;
import com.elderly.entity.AiQuestionRecord;
import com.elderly.entity.FaqQa;
import com.elderly.mapper.AiQuestionRecordMapper;
import com.elderly.service.AiChatService;
import com.elderly.util.DeepSeekUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * AI 问答服务实现：DeepSeek 大模型优先，失败时降级到内置规则式知识库（政务办事/手机基础操作/反诈/便民生活）
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AiChatServiceImpl implements AiChatService {

    private final AiQuestionRecordMapper aiQuestionRecordMapper;
    private final DeepSeekUtil deepSeekUtil;
    private final DeepSeekConfig deepSeekConfig;
    private final PointService pointService;
    private final SysConfigService sysConfigService;
    private final FaqQaService faqQaService;

    /** 大模型是否可用：后台 ai_enabled 开关（缺省取 yml）且已配置密钥 */
    private boolean llmEnabled() {
        boolean enabled = sysConfigService.getBool("ai_enabled", deepSeekConfig.isEnabled());
        return enabled && deepSeekUtil.hasUsableKey();
    }

    /** 兜底引导语 */
    private static final String FALLBACK =
            "抱歉，我暂时没有理解您的问题。您可以试试这样问：\"老年证怎么办理\"、\"怎么连WiFi\"、" +
            "\"接到公检法电话怎么办\"、\"怎么网上挂号\" 等。也可以在课程中搜索相关主题，或拨打 12345 政务服务便民热线咨询，欢迎继续提问！";

    /** 知识库问答条目 */
    private static final List<Qa> KNOWLEDGE_BASE = List.of(
            // ---------- 通用问候 ----------
            new Qa(List.of("你好", "您好", "hello", "hi", "在吗"),
                    "您好！我是老年数字素养学习助手，可以为您解答政务办事、手机基础操作、防诈骗、便民生活等方面的问题。请问有什么可以帮您？"),
            // ---------- 政务办事 ----------
            new Qa(List.of("老年证", "老年优待证", "老年卡", "优待证"),
                    "办理老年优待证（老年卡）：请携带本人身份证和近期一寸照片，到户籍所在地的社区或政务服务中心老龄窗口办理。部分地区支持在\"浙里办\"\"随申办\"等政务APP上在线申领，审核通过后快递到家。"),
            new Qa(List.of("养老金", "社保认证", "资格认证", "刷脸认证"),
                    "养老金领取资格认证：每年可通过\"掌上12333\"APP或当地人社部门APP进行人脸识别认证，也可以到社区社保服务窗口现场认证。不会使用手机的老人可让子女或社区工作人员协助，认证不产生任何费用。"),
            new Qa(List.of("医保", "报销", "异地就医", "备案"),
                    "医保就医与报销：看病时持社保卡（医保卡）直接结算；异地就医前请先在\"国家医保服务平台\"APP或当地医保局办理异地就医备案，备案后在外地住院也能直接结算报销。"),
            new Qa(List.of("身份证", "到期", "换领", "补办"),
                    "身份证到期换领：请携带户口本和旧身份证，到户籍所在地派出所或政务服务中心户籍窗口办理，一般20个工作日内可取证，加急10个工作日。换证期间可申领临时身份证应急使用。"),
            new Qa(List.of("缴费", "交费", "水电费", "电费", "水费", "燃气费", "话费"),
                    "水电燃气费、手机话费缴纳：打开微信或支付宝，搜索\"生活缴费\"，选择所在城市和缴费单位，输入户号即可在线缴纳。也可以到社区便民缴费点或营业厅现场办理。"),
            new Qa(List.of("公交卡", "免费乘车", "乘车卡"),
                    "老年公交卡（老年免费乘车卡）：请携带身份证和近期一寸照片到公交公司指定网点办理，办卡后乘坐市内公交可享受免费或优惠。请勿把卡借给他人使用。"),
            // ---------- 手机基础操作 ----------
            new Qa(List.of("wifi", "wifi", "无线网络", "无线网", "连网", "连接网络"),
                    "连接WiFi：打开手机\"设置\"，点击\"无线网络\"（WLAN），打开开关，在列表中选择自己家的WiFi名称，输入密码即可连接。注意不要连接陌生、无密码的WiFi，谨防信息泄露。"),
            new Qa(List.of("字体", "字号", "看不清", "字太小", "大字"),
                    "调大手机字体：打开\"设置\"→\"显示\"→\"字体大小\"（有的手机叫\"字体与显示大小\"），拖动滑块调大字体，界面文字就会变大变清晰。"),
            new Qa(List.of("视频通话", "视频", "微信视频"),
                    "视频通话：打开微信，找到要通话的联系人，进入聊天界面，点击右下角\"+\"，选择\"视频通话\"即可。也可以点击联系人头像旁的电话图标切换到视频。"),
            new Qa(List.of("截图", "截屏"),
                    "手机截图：同时按住手机侧面的\"电源键\"和\"音量减键\"即可截图，截图后可在相册中查看。也可以开启\"三指下滑截图\"等快捷手势。"),
            new Qa(List.of("下载", "安装", "软件", "app", "应用"),
                    "安装软件：在手机自带的应用商店（如华为应用市场、应用宝、苹果App Store）搜索需要的软件，点击\"安装\"。请只在应用商店下载，不要点击短信或网页里的陌生链接安装，防止中毒。"),
            new Qa(List.of("清理", "内存", "垃圾", "卡顿", "变卡"),
                    "清理手机内存：使用手机自带的\"手机管家\"或\"清理\"功能，点击\"一键清理\"，可清理缓存垃圾。注意不要随意删除照片和微信聊天记录，重要资料建议定期备份。"),
            new Qa(List.of("闹钟", "提醒", "吃药提醒", "备忘"),
                    "设置闹钟提醒：打开手机\"时钟\"应用，点击\"闹钟\"，点右下角\"+\"添加闹钟，设置好时间并点击\"保存\"即可。还可以设置每周重复提醒吃药、量血压。"),
            new Qa(List.of("声音", "音量", "听不见", "铃声"),
                    "手机音量调节：手机侧面有音量键，按上加大声音；也可以在\"设置\"→\"声音\"中分别调节铃声、媒体音量。听不清通话时可开启\"免提\"。"),
            // ---------- 反诈宣传 ----------
            new Qa(List.of("公检法", "警察", "法院", "涉嫌", "洗钱", "安全账户"),
                    "防诈骗提醒：公检法机关绝不会通过电话办案，更不会要求您转账到\"安全账户\"、索要银行卡密码或验证码。接到自称警察、法院的电话说您涉嫌犯罪时，直接挂断并拨打110核实。"),
            new Qa(List.of("中奖", "领奖", "奖金", "抽奖"),
                    "防诈骗提醒：凡是短信、电话通知您\"中大奖\"\"领补贴\"，要求先交手续费、保证金才能领奖的，都是诈骗。天上不会掉馅饼，直接删除短信、挂断电话即可。"),
            new Qa(List.of("保健品", "免费体检", "免费讲座", "推销"),
                    "防诈骗提醒：打着\"免费体检\"\"免费讲座\"旗号推销高价保健品、理疗仪的多是骗局，还会套取您的身份信息。请到正规医院体检，购买药品请认准药店和\"国药准字\"。"),
            new Qa(List.of("冒充子女", "冒充孙子", "出事了", "急需用钱", "汇款"),
                    "防诈骗提醒：如果收到\"儿子/孙子出事了，急需用钱\"的电话或微信消息，请先冷静，务必拨通子女的常用电话核实身份，千万不要急着转账汇款，谨防冒充亲友诈骗。"),
            new Qa(List.of("投资", "理财", "高回报", "非法集资", "炒股"),
                    "防诈骗提醒：承诺\"高收益、保本返利\"的投资理财多是非法集资和诈骗，所谓\"理财群\"\"炒股大师\"更不可信。投资理财请选择正规银行和金融机构，拿不准就咨询子女。"),
            new Qa(List.of("客服", "退款", "验证码"),
                    "防诈骗提醒：正规电商客服不会通过电话或短信索要您的验证码、银行卡密码。凡是自称\"客服\"说要\"退款\"\"理赔\"、让您提供验证码或下载屏幕共享软件的，都是诈骗，验证码绝不能告诉任何人。"),
            // ---------- 便民生活 ----------
            new Qa(List.of("挂号", "医院", "看病", "预约"),
                    "网上预约挂号：微信搜索您要就诊的医院公众号，关注后点击\"预约挂号\"，选择科室和医生，用身份证绑定就诊人信息即可挂号。不会操作可以让家人协助，也可以到医院现场挂号。"),
            new Qa(List.of("打车", "叫车", "出租车"),
                    "手机打车：下载\"滴滴出行\"等叫车软件并注册，输入出发地和目的地，点击\"呼叫出租车\"，车辆到达后核对车牌号再上车，下车前在手机端支付车费。"),
            new Qa(List.of("外卖", "点餐", "吃饭", "买菜"),
                    "点外卖/买菜：下载\"美团\"或\"饿了么\"，定位到您所在地址，选择想吃的餐厅和菜品，填写收货地址，在线支付后等待骑手送餐上门即可。"),
            new Qa(List.of("导航", "地图", "去哪", "迷路"),
                    "手机导航：打开\"高德地图\"或\"百度地图\"，在搜索框输入要去的地点，点击\"路线\"选择\"公交/驾车/步行\"，按照语音提示出行即可。不会操作可以让家人帮忙设置一次。"),
            new Qa(List.of("扫码", "付款", "收付款", "支付"),
                    "扫码支付：打开微信或支付宝，点击\"扫一扫\"扫描商家的收款码，输入金额并输入支付密码即可付款；收款时点击\"收付款\"出示自己的付款码给商家扫码。注意付款前看清金额。"),
            new Qa(List.of("火车票", "高铁", "12306", "买票"),
                    "网上买火车票：下载\"铁路12306\"官方APP，注册并添加乘车人信息，选择出发地和目的地、日期查询车次，选好座位后在线支付，进站刷身份证即可乘车。切勿在第三方网站购买\"加速包\"。")
    );

    @Override
    public ChatReply chat(Long userId, String question) {
        // 优先级：① 人工审核 FAQ 权威问答 → ② DeepSeek 大模型 → ③ 内置本地知识库
        ChatReply reply;
        FaqQa faq = faqQaService.match(question);
        if (faq != null) {
            reply = ChatReply.faq(faq.getAnswer());
            faqQaService.incrHit(faq.getId());
            log.info("问答命中审核FAQ(id={}, 命中{}次)：{}", faq.getId(),
                    faq.getHitCount() == null ? 0 : faq.getHitCount() + 1,
                    question == null ? "" : question.substring(0, Math.min(20, question.length())));
        } else if (llmEnabled()) {
            try {
                reply = ChatReply.ai(deepSeekUtil.ask(question));
            } catch (BizException e) {
                log.warn("DeepSeek 不可用，降级到内置知识库: {}", e.getMessage());
                reply = ChatReply.local(matchAnswer(question));
            }
        } else {
            reply = ChatReply.local(matchAnswer(question));
        }
        // 记录问答历史
        AiQuestionRecord record = new AiQuestionRecord();
        record.setUserId(userId);
        record.setQuestion(question);
        record.setAnswer(reply.answer());
        aiQuestionRecordMapper.insert(record);
        // 问答积分（受 QA 规则每日次数上限约束，失败不影响问答主流程）
        if (userId != null) {
            try {
                pointService.awardByRule(userId, "QA", record.getId());
            } catch (Exception e) {
                log.warn("问答积分发放失败: {}", e.getMessage());
            }
        }
        return reply;
    }

    /** 按关键词匹配知识库 */
    private String matchAnswer(String question) {
        if (question == null || question.trim().isEmpty()) {
            return FALLBACK;
        }
        String q = question.trim();
        for (Qa qa : KNOWLEDGE_BASE) {
            for (String keyword : qa.keywords) {
                if (q.contains(keyword)) {
                    return qa.answer;
                }
            }
        }
        return FALLBACK;
    }

    /** 知识库条目 */
    private static final class Qa {
        private final List<String> keywords;
        private final String answer;

        Qa(List<String> keywords, String answer) {
            this.keywords = keywords;
            this.answer = answer;
        }
    }
}
