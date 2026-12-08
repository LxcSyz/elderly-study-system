/**
 * 接口类型定义
 * 字段与后端实体（backend/src/main/java/com/elderly/entity）保持一致，
 * 非表字段（如 courseTitle、userName）为后端列表填充用的附加字段。
 */

/** 后端统一响应体：{code, msg, data} */
export interface ApiResult<T = unknown> {
  code: number
  msg: string
  data: T
}

/** 分页结果（MyBatis-Plus Page 或后端自定义 list 结构） */
export interface PageResult<T> {
  records?: T[]
  list?: T[]
  total: number
  size?: number
  current?: number
  pages?: number
}

/** 通用分页查询参数 */
export interface PageQuery {
  pageNum?: number
  pageSize?: number
  keyword?: string
  [key: string]: unknown
}

/** 通用时间区间查询参数（分析类接口使用） */
export interface AnalysisQuery {
  dataScope?: string
  startDate?: string
  endDate?: string
  province?: string
  [key: string]: unknown
}

// ============ 课程 / 分类 ============

/** 课程信息 CourseInfo */
export interface Course {
  id: number
  categoryId: number
  title: string
  cover?: string
  content?: string
  videoUrl?: string
  intro?: string
  /** 课程时长（分钟） */
  duration?: number
  /** 完成奖励积分 */
  pointsReward?: number
  /** 前端兜底展示用的积分字段 */
  points?: number
  /** 1上架 0下架 */
  status?: number
  province?: string
  city?: string
  district?: string
  /** 当前用户是否已收藏 */
  favorite?: boolean
  categoryName?: string
  createTime?: string
  updateTime?: string
  /** 推荐来源：规则/ALS/ItemCF 等 */
  recommendationSources?: string[]
  recommendationReason?: string
  recommendationDataScope?: string
}

/** 课程分类 CourseCategory（children 为树形结构） */
export interface CourseCategory {
  id: number
  parentId: number
  categoryName: string
  sort?: number
  status?: number
  createTime?: string
  children?: CourseCategory[]
}

// ============ 用户 / 认证 ============

/** 登录参数 */
export interface LoginParams {
  username: string
  password: string
}

/** 登录结果 */
export interface LoginResult {
  token: string
  userInfo: UserInfo
}

/** 注册参数 */
export interface RegisterParams {
  username: string
  password: string
  nickname?: string
  phone?: string
  province?: string
  city?: string
  district?: string
}

/** 用户信息（SysUser 输出，password 不返回） */
export interface UserInfo {
  id: number
  username: string
  nickname?: string
  phone?: string
  avatar?: string
  roleId?: number
  roleName?: string
  roleKey?: string
  points?: number
  province?: string
  city?: string
  district?: string
  /** 界面字号百分比 100/115/130 */
  fontScale?: number
  /** 高对比度 0/1 */
  highContrast?: number
  /** 字体加粗 0/1 */
  fontBold?: number
  /** 行距百分比 140/160/190 */
  lineHeight?: number
  /** 朗读音色编码 */
  voice?: string
  /** 1正常 0禁用 */
  status?: number
  /** 1模拟数据用户 */
  isMock?: number
  createTime?: string
  updateTime?: string
}

/** 资料更新参数 */
export interface ProfileUpdateParams {
  nickname?: string
  phone?: string
  avatar?: string
  province?: string
  city?: string
  district?: string
  fontScale?: number
  highContrast?: number
  fontBold?: number
  lineHeight?: number
  voice?: string
}

/** 修改密码参数 */
export interface ChangePasswordParams {
  oldPassword: string
  newPassword: string
}

// ============ 学习记录 ============

/** 学习记录 StudyRecord */
export interface StudyRecordItem {
  id: number
  userId: number
  courseId: number
  /** 学习进度 0-100 */
  progress?: number
  /** 是否完成 0/1 */
  isFinish?: number
  /** 完成积分是否已发放 0/1 */
  awarded?: number
  /** 累计学习时长（分钟） */
  studyTime?: number
  lastStudyTime?: string
  createTime?: string
  courseTitle?: string
  cover?: string
  userName?: string
}

/** 保存学习进度参数 */
export interface StudyRecordParams {
  courseId: number
  progress: number
  studyTime?: number
}

// ============ 积分 / 奖品 ============

/** 积分变动记录 PointRecord */
export interface PointRecordItem {
  id: number
  userId: number
  changeAmount: number
  balance: number
  changeType: string
  remark?: string
  refId?: number
  createTime?: string
}

/** 积分规则 PointRule */
export interface PointRuleItem {
  id: number
  ruleCode: string
  ruleName: string
  points: number
  dailyLimit?: number
  enabled?: number
  remark?: string
}

/** 积分首页汇总 */
export interface PointSummary {
  points: number
  todayEarned?: number
  checkinToday?: boolean
  [key: string]: unknown
}

/** 奖品 Prize */
export interface PrizeItem {
  id: number
  name: string
  cover?: string
  pointsCost: number
  stock: number
  description?: string
  /** 1上架 0下架 */
  status?: number
  createTime?: string
  updateTime?: string
}

/** 兑换记录 PrizeExchange */
export interface PrizeExchangeItem {
  id: number
  userId: number
  prizeId: number
  prizeName: string
  pointsCost: number
  /** PENDING待发放 DONE已发放 CANCEL已取消 */
  status: string
  createTime?: string
  handleTime?: string
  handlerId?: number
  userName?: string
}

/** 兑换处理参数 */
export interface ExchangeHandleParams {
  id: number
  status: string
}

// ============ 消息 / 公告 ============

/** 站内消息 UserMessage */
export interface MessageItem {
  id: number
  userId: number
  title: string
  content: string
  msgType?: string
  bizId?: number
  isRead: number
  createTime?: string
}

/** 消息汇总 */
export interface MessageSummary {
  unreadCount: number
  [key: string]: unknown
}

/** 公告 Announcement */
export interface AnnouncementItem {
  id: number
  title: string
  content: string
  annType?: string
  status?: number
  publishTime?: string
  createBy?: number
  createTime?: string
  updateTime?: string
}

// ============ 政务服务 ============

/** 办事入口 GovServiceEntity */
export interface GovServiceItem {
  id: number
  name: string
  icon?: string
  serviceUrl?: string
  /** GLOBAL 全国 / LOCAL 本地 */
  scope?: string
  province?: string
  city?: string
  sort?: number
  status?: number
  createTime?: string
}

/** 政务政策 GovPolicy */
export interface GovPolicyItem {
  id: number
  title: string
  content: string
  source?: string
  policyLevel?: string
  province?: string
  city?: string
  govUrl?: string
  publishTime?: string
  status?: number
  createTime?: string
  updateTime?: string
}

/** 政务首页聚合 */
export interface GovHome {
  services?: GovServiceItem[]
  policies?: GovPolicyItem[]
  [key: string]: unknown
}

// ============ 问答 / 陪伴 ============

/** 审核问答库 FaqQa */
export interface FaqItem {
  id: number
  question: string
  keywords?: string
  answer: string
  category?: string
  status?: number
  hitCount?: number
  createTime?: string
  updateTime?: string
}

/** 陪伴话术 AiCompanionScript */
export interface CompanionScriptItem {
  id: number
  scene?: string
  keyword?: string
  title?: string
  content: string
  enabled: number
  sort?: number
  createTime?: string
  updateTime?: string
}

/** 今日贴心推荐 */
export interface DailyTip {
  greeting?: string
  tip?: string
  courses?: Course[]
  [key: string]: unknown
}

/** AI 问答参数 */
export interface AiChatParams {
  question: string
  [key: string]: unknown
}

/** AI 问答结果 */
export interface AiChatResult {
  answer: string
  source?: string
  [key: string]: unknown
}

// ============ 提醒 ============

/** 定时语音提醒 Reminder */
export interface ReminderItem {
  id: number
  userId: number
  title: string
  content: string
  /** DAILY/WEEKLY/MONTHLY/ONCE */
  remindType: string
  /** HH:mm:ss */
  remindTime: string
  dayOfWeek?: number
  dayOfMonth?: number
  nextTriggerTime?: string
  enabled: number
  triggeredToday?: boolean
  createTime?: string
  updateTime?: string
}

/** 提醒模板 ReminderTemplate */
export interface ReminderTemplateItem {
  id: number
  templateName: string
  title: string
  content: string
  remindType: string
  remindTime: string
  dayOfWeek?: number
  dayOfMonth?: number
  enabled: number
  sort?: number
  createTime?: string
  updateTime?: string
}

// ============ 系统配置 / 字典 / 权限 ============

/** 系统参数 SysConfig */
export interface SysConfigItem {
  id: number
  configKey: string
  configValue: string
  configName?: string
  remark?: string
  updateTime?: string
}

/** 字典类型 SysDict */
export interface DictTypeItem {
  id: number
  dictCode: string
  dictName: string
  remark?: string
  status?: number
}

/** 字典项 SysDictItem */
export interface DictItemItem {
  id: number
  dictCode: string
  itemText: string
  itemValue: string
  sort?: number
  status?: number
}

/** 角色 SysRole */
export interface RoleItem {
  id: number
  roleName: string
  roleKey: string
  remark?: string
  createTime?: string
}

/** 菜单/权限树 SysMenu */
export interface MenuItem {
  id: number
  parentId?: number
  menuName: string
  path?: string
  perms?: string
  menuType?: string
  sort?: number
  children?: MenuItem[]
}

/** 操作日志 SysOperationLog */
export interface OpLogItem {
  id: number
  userId?: number
  username?: string
  operation?: string
  method?: string
  params?: string
  ip?: string
  createTime?: string
}

// ============ Spark 分析结果 ============

/** K-Means 人群聚类 AnalysisResult */
export interface StudyCluster {
  id: number
  clusterId: number
  clusterName: string
  userCount: number
  avgStudyTime: number
  avgFinishRate: number
  description?: string
  createTime?: string
}

/** 课程热度排行 AnalysisCourseHot */
export interface CourseHotItem {
  id: number
  rankNo: number
  courseId: number
  title: string
  studyCount: number
  createTime?: string
}

/** 课程分类占比 AnalysisCategoryShare */
export interface CategoryShareItem {
  id: number
  categoryName: string
  studyCount: number
  shareRate: number
  createTime?: string
}

/** 学习趋势 AnalysisStudyTrend */
export interface StudyTrendItem {
  id: number
  studyDate: string
  studyCount: number
  studyDurationMin: number
  createTime?: string
}

/** 关联规则 AnalysisAssociationRule */
export interface AssociationRuleItem {
  id: number
  antecedentIds: string
  antecedentTitles: string
  consequentIds: string
  consequentTitles: string
  confidence: number
  support: number
  lift?: number
  createTime?: string
}

/** 词频 AnalysisWordFreq */
export interface WordFreqItem {
  id: number
  rankNo: number
  word: string
  freq: number
  createTime?: string
}

/** 文本分类 AnalysisTextClassify */
export interface TextClassifyItem {
  id: number
  province: string
  category: string
  questionCount: number
  avgConfidence: number
  minConfidence?: number
  highConfidenceCount?: number
  createTime?: string
}

/** 分类标注复核记录 */
export interface ClassificationReviewItem {
  id: number
  question: string
  category?: string
  confidence?: number
  reviewToken?: string
  [key: string]: unknown
}

/** Spark 任务元数据 */
export interface AnalysisTaskItem {
  code: string
  name: string
  resultCount?: number
  lastRunTime?: string
  [key: string]: unknown
}

/** 分析进度 */
export interface AnalysisProgress {
  running: boolean
  current?: string
  finished?: number
  total?: number
  [key: string]: unknown
}

/** 分地区学情统计 */
export interface RegionStatsItem {
  province: string
  userCount?: number
  studyCount?: number
  avgStudyTime?: number
  cities?: RegionStatsItem[]
  [key: string]: unknown
}

// ============ 天气 / 周报 ============

/** 天气信息 */
export interface WeatherInfo {
  region?: string
  condition?: string
  temperature?: number
  weatherAvailable?: boolean
  status?: string
  message?: string
  advisories?: Array<{ description: string; [key: string]: unknown }>
  [key: string]: unknown
}

/** 个人学习周报 */
export interface StudyBrief {
  [key: string]: unknown
}

// ============ TTS ============

/** TTS 生成参数 */
export interface TtsGenerateParams {
  text: string
  voice?: string
  speed?: number
  [key: string]: unknown
}

/** TTS 生成结果 */
export interface TtsGenerateResult {
  url: string
  filename?: string
  cached?: boolean
}

/** TTS 分句结果 */
export interface TtsSegmentResult {
  segments: string[]
}

/** 语音包 */
export interface TtsVoicePack {
  code: string
  name: string
  gender?: string
  type?: string
  local?: boolean
  speeds?: number[]
  [key: string]: unknown
}

/** 语音包列表 */
export interface TtsVoiceResult {
  packs: TtsVoicePack[]
}

/** TTS 预热进度 */
export interface TtsPrewarmProgress {
  running: boolean
  finished?: number
  total?: number
  [key: string]: unknown
}

/** TTS 音频文件 */
export interface TtsAudioItem {
  filename: string
  url?: string
  size?: number
  createTime?: string
  [key: string]: unknown
}

// ============ 通用 ============

/** 文件上传结果 */
export interface UploadResult {
  url: string
  filename?: string
}

/** 简单计数结果（收藏、检查类接口） */
export interface CountResult {
  count?: number
  favorited?: boolean
  [key: string]: unknown
}
