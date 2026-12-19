export const NATIVE_REMINDER_CHANNEL_ID = 'elderly-reminders'
export const NATIVE_REMINDER_ID_BASE = 100000

export interface SchedulableReminder {
  id: number
  title?: string | null
  content?: string | null
  remindType?: string | null
  remindTime?: string | null
  dayOfWeek?: number | null
  dayOfMonth?: number | null
  nextTriggerTime?: string | null
  enabled?: number | boolean | null
}

export interface NativeReminderNotification {
  id: number
  title: string
  body: string
  channelId: string
  extra: {
    reminderId: number
    title: string
    content: string
  }
  schedule: {
    at?: Date
    on?: {
      hour: number
      minute: number
      weekday?: number
      day?: number
    }
    repeats?: boolean
    allowWhileIdle: boolean
  }
}

/**
 * 将后端 ISO 星期（1=周一 ... 7=周日）转换为 Capacitor LocalNotifications 星期（1=周日, 2=周一 ... 7=周六）。
 */
export function isoWeekdayToCapacitorWeekday(isoDay: number | null | undefined): number {
  const n = Number(isoDay)
  if (!Number.isInteger(n) || n < 1 || n > 7) return 2 // 默认周一
  return n === 7 ? 1 : n + 1
}

/** 生成确定性的 32 位正整数通知 ID，避免与其他通知冲突 */
export function toNativeNotificationId(reminderId: number): number {
  const numeric = Math.abs(Math.trunc(Number(reminderId) || 0))
  return NATIVE_REMINDER_ID_BASE + (numeric % 2000000000)
}

export function isManagedNotificationId(id: number): boolean {
  return Number.isInteger(id) && id >= NATIVE_REMINDER_ID_BASE
}

/** 解析 HH:mm 或 HH:mm:ss */
export function parseHourMinute(remindTime: string | null | undefined): { hour: number; minute: number } | null {
  if (!remindTime) return null
  const match = String(remindTime).trim().match(/^(\d{1,2}):(\d{2})/)
  if (!match) return null
  const hour = Number(match[1])
  const minute = Number(match[2])
  if (hour < 0 || hour > 23 || minute < 0 || minute > 59) return null
  return { hour, minute }
}

/** 解析本地日期时间字符串（兼容 "YYYY-MM-DD HH:mm:ss" 与 ISO 格式） */
export function parseLocalDateTime(raw: string | null | undefined): Date | null {
  if (!raw) return null
  const trimmed = String(raw).trim()
  const match = trimmed.match(/^(\d{4})-(\d{2})-(\d{2})[T\s](\d{2}):(\d{2})(?::(\d{2}))?/)
  if (match) {
    const [, y, mo, d, h, mi, s = '0'] = match
    const date = new Date(Number(y), Number(mo) - 1, Number(d), Number(h), Number(mi), Number(s), 0)
    return Number.isNaN(date.getTime()) ? null : date
  }
  const fallback = new Date(trimmed)
  return Number.isNaN(fallback.getTime()) ? null : fallback
}

/**
 * 将后端提醒列表转换为 Capacitor LocalNotifications 调度列表。
 * 仅调度 enabled=1 且时间配置合法的提醒；ONCE 类型仅调度未来时间。
 */
export function buildNativeReminderNotifications(
  reminders: SchedulableReminder[],
  now: Date = new Date()
): NativeReminderNotification[] {
  const result: NativeReminderNotification[] = []
  for (const r of reminders || []) {
    if (r.enabled !== 1 && r.enabled !== true) continue
    if (!Number.isFinite(Number(r.id))) continue

    const title = (r.title || '定时提醒').trim()
    const content = (r.content || '您有一条定时提醒').trim()
    const base = {
      id: toNativeNotificationId(Number(r.id)),
      title: `⏰ ${title}`,
      body: content,
      channelId: NATIVE_REMINDER_CHANNEL_ID,
      extra: {
        reminderId: Number(r.id),
        title,
        content
      }
    }

    const type = String(r.remindType || 'DAILY').toUpperCase()
    if (type === 'ONCE') {
      const target = parseLocalDateTime(r.nextTriggerTime)
      if (!target || target.getTime() <= now.getTime()) continue
      result.push({
        ...base,
        schedule: {
          at: target,
          allowWhileIdle: true
        }
      })
      continue
    }

    const hm = parseHourMinute(r.remindTime)
    if (!hm) continue

    if (type === 'DAILY') {
      result.push({
        ...base,
        schedule: {
          on: { hour: hm.hour, minute: hm.minute },
          repeats: true,
          allowWhileIdle: true
        }
      })
    } else if (type === 'WEEKLY') {
      result.push({
        ...base,
        schedule: {
          on: {
            weekday: isoWeekdayToCapacitorWeekday(r.dayOfWeek),
            hour: hm.hour,
            minute: hm.minute
          },
          repeats: true,
          allowWhileIdle: true
        }
      })
    } else if (type === 'MONTHLY') {
      const day = Number(r.dayOfMonth)
      if (!Number.isInteger(day) || day < 1 || day > 31) continue
      result.push({
        ...base,
        schedule: {
          on: { day, hour: hm.hour, minute: hm.minute },
          repeats: true,
          allowWhileIdle: true
        }
      })
    }
  }
  return result
}
