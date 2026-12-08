import request from '../utils/request'
import type {
  ApiResult,
  ExchangeHandleParams,
  PageQuery,
  PageResult,
  PrizeExchangeItem,
  PrizeItem
} from './types'

// 可兑换奖品列表
export function getPrizeList(): Promise<ApiResult<PrizeItem[]>> {
  return request.get<any, ApiResult<PrizeItem[]>>('/prize/list')
}

// 兑换奖品
export function exchangePrize(id: number): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>(`/prize/exchange/${id}`)
}

// 我的兑换记录
export function getMyExchanges(): Promise<ApiResult<PrizeExchangeItem[]>> {
  return request.get<any, ApiResult<PrizeExchangeItem[]>>('/prize/my')
}

// 管理端：奖品列表
export function getAdminPrizeList(): Promise<ApiResult<PrizeItem[]>> {
  return request.get<any, ApiResult<PrizeItem[]>>('/prize/admin/list')
}

// 管理端：新增/修改奖品
export function savePrize(data: Partial<PrizeItem> & { id?: number }): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/prize/admin/save', data)
}

// 管理端：删除奖品
export function deletePrize(id: number): Promise<ApiResult<null>> {
  return request.delete<any, ApiResult<null>>(`/prize/admin/delete/${id}`)
}

// 管理端：兑换明细分页
export function getExchangePage(params: PageQuery): Promise<ApiResult<PageResult<PrizeExchangeItem>>> {
  return request.get<any, ApiResult<PageResult<PrizeExchangeItem>>>('/exchange/page', { params })
}

// 管理端：发放 / 取消兑换
export function handleExchange(data: ExchangeHandleParams): Promise<ApiResult<null>> {
  return request.post<any, ApiResult<null>>('/exchange/handle', data)
}
