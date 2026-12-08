import request from '../utils/request'
import type {
  AnalysisProgress,
  AnalysisQuery,
  AnalysisTaskItem,
  ApiResult,
  AssociationRuleItem,
  CategoryShareItem,
  ClassificationReviewItem,
  CourseHotItem,
  PageQuery,
  PageResult,
  RegionStatsItem,
  StudyCluster,
  StudyTrendItem,
  TextClassifyItem,
  WordFreqItem
} from './types'

// Spark 任务 / 模拟数据生成耗时较长（10 万条日志下全量分析约数分钟），
// 单独放宽超时到 10 分钟，覆盖全局 20s 默认值
const LONG_TIMEOUT = 10 * 60 * 1000

/** 分析结果可能直接返回数组，也可能包在分页/列表对象中 */
type ListOrPage<T> = T[] | PageResult<T>

// 学习人群聚类分析（触发 Spark K-Means 并返回结果）
export function getStudyCluster(params: AnalysisQuery): Promise<ApiResult<StudyCluster[]>> {
  return request.get<any, ApiResult<StudyCluster[]>>('/analysis/studyCluster', { params, timeout: LONG_TIMEOUT })
}

// 分析结果（只读，不触发分析）
export function getAnalysisResult(params: AnalysisQuery): Promise<ApiResult<StudyCluster[]>> {
  return request.get<any, ApiResult<StudyCluster[]>>('/analysis/result', { params })
}

// 课程热度排行（只读）
export function getCourseHot(params: AnalysisQuery): Promise<ApiResult<ListOrPage<CourseHotItem>>> {
  return request.get<any, ApiResult<ListOrPage<CourseHotItem>>>('/analysis/courseHot', { params })
}

// 课程分类占比（只读）
export function getCategoryShare(params: AnalysisQuery): Promise<ApiResult<ListOrPage<CategoryShareItem>>> {
  return request.get<any, ApiResult<ListOrPage<CategoryShareItem>>>('/analysis/categoryShare', { params })
}

// 学习趋势（只读）
export function getStudyTrend(params: AnalysisQuery): Promise<ApiResult<ListOrPage<StudyTrendItem>>> {
  return request.get<any, ApiResult<ListOrPage<StudyTrendItem>>>('/analysis/studyTrend', { params })
}

export function getStudyTrendSnapshot(): Promise<ApiResult<Record<string, unknown>>> {
  return request.get<any, ApiResult<Record<string, unknown>>>('/analysis/studyTrendSnapshot')
}

// 课程关联规则（只读）
export function getAssociation(params: AnalysisQuery): Promise<ApiResult<ListOrPage<AssociationRuleItem>>> {
  return request.get<any, ApiResult<ListOrPage<AssociationRuleItem>>>('/analysis/association', { params })
}

// 问答热点词频（只读）
export function getWordFreq(params: AnalysisQuery): Promise<ApiResult<ListOrPage<WordFreqItem>>> {
  return request.get<any, ApiResult<ListOrPage<WordFreqItem>>>('/analysis/wordFreq', { params })
}

// 问答文本分类结果（朴素贝叶斯：地区 × 业务双维度，只读）
export function getTextClassify(params: AnalysisQuery): Promise<ApiResult<ListOrPage<TextClassifyItem>>> {
  return request.get<any, ApiResult<ListOrPage<TextClassifyItem>>>('/analysis/textClassify', { params })
}

export function getClassificationReviews(params: PageQuery): Promise<ApiResult<ListOrPage<ClassificationReviewItem>>> {
  return request.get<any, ApiResult<ListOrPage<ClassificationReviewItem>>>('/analysis/classification-review', { params })
}

/** 分类标注保存参数 */
export interface ClassificationLabelParams {
  category: string
  question: string
  reviewToken: string
}

export function saveClassificationLabel(
  id: number,
  category: string,
  question: string,
  reviewToken: string
): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>(`/analysis/classification-review/${id}`, { category, question, reviewToken })
}

export function deleteClassificationLabel(
  id: number,
  question: string,
  reviewToken: string
): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/analysis/classification-review/${id}`, { data: { question, reviewToken } })
}

/** 一键分析启动结果 */
export interface RunAllResult {
  started?: boolean
  running?: boolean
  [key: string]: unknown
}

// 一键运行全部 6 个 Spark 分析任务（local 内嵌 / YARN 集群，由后端 spark.mode 决定）
export function runAllAnalyses(): Promise<ApiResult<RunAllResult>> {
  return request.post<any, ApiResult<RunAllResult>>('/analysis/runAll', null, { timeout: 8 * LONG_TIMEOUT })
}

// 一键分析进度轮询
export function getAnalysisProgress(): Promise<ApiResult<AnalysisProgress>> {
  return request.get<any, ApiResult<AnalysisProgress>>('/analysis/progress', { silent: true })
}

// Spark 任务目录（8 个任务元数据 + 结果条数/最近运行时间）
export function getTaskList(): Promise<ApiResult<AnalysisTaskItem[]>> {
  return request.get<any, ApiResult<AnalysisTaskItem[]>>('/analysis/tasks', { silent: true })
}

// 单独触发一个 Spark 分析任务
export function runAnalysisTask(task: string): Promise<ApiResult<RunAllResult>> {
  return request.post<any, ApiResult<RunAllResult>>(`/analysis/run/${task}`, null, { timeout: LONG_TIMEOUT })
}

// 生成模拟数据（仅管理员）
export function genMockData(params: AnalysisQuery): Promise<ApiResult<Record<string, unknown>>> {
  return request.post<any, ApiResult<Record<string, unknown>>>('/analysis/genData', null, { params, timeout: LONG_TIMEOUT })
}

// 清理模拟数据（仅管理员）
export function clearMockData(): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/analysis/clearMockData', null, { timeout: LONG_TIMEOUT })
}

// 分地区学情统计（省级汇总；传 province 附带市级下钻）
export function getRegionStats(params: AnalysisQuery): Promise<ApiResult<RegionStatsItem[]>> {
  return request.get<any, ApiResult<RegionStatsItem[]>>('/analysis/regionStats', { params })
}
