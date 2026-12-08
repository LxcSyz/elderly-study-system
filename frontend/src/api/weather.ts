import request from '../utils/request'
import type { ApiResult, WeatherInfo } from './types'

export function getWeather(): Promise<ApiResult<WeatherInfo>> {
  return request.get<any, ApiResult<WeatherInfo>>('/weather/current', { silent: true, timeout: 30000 })
}
