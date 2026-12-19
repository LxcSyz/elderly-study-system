import test from 'node:test'
import assert from 'node:assert/strict'
import {
  NATIVE_REMINDER_CHANNEL_ID,
  NATIVE_REMINDER_ID_BASE,
  buildNativeReminderNotifications,
  isoWeekdayToCapacitorWeekday,
  toNativeNotificationId
} from '../src/utils/reminderSchedule.ts'

test('maps ISO weekdays (1=Mon..7=Sun) to Capacitor weekdays (1=Sun..7=Sat)', () => {
  assert.equal(isoWeekdayToCapacitorWeekday(1), 2)
  assert.equal(isoWeekdayToCapacitorWeekday(2), 3)
  assert.equal(isoWeekdayToCapacitorWeekday(6), 7)
  assert.equal(isoWeekdayToCapacitorWeekday(7), 1)
  assert.equal(isoWeekdayToCapacitorWeekday(null), 2)
})

test('builds daily, weekly, monthly, and future once schedules while skipping disabled or expired ones', () => {
  const now = new Date(2026, 11, 13, 9, 0, 0)
  const notifications = buildNativeReminderNotifications([
    {
      id: 1,
      title: '吃药提醒',
      content: '饭后记得吃降压药',
      remindType: 'DAILY',
      remindTime: '08:30:00',
      enabled: 1
    },
    {
      id: 2,
      title: '周日复查',
      content: '今天去社区医院量血压',
      remindType: 'WEEKLY',
      remindTime: '09:15:00',
      dayOfWeek: 7,
      enabled: 1
    },
    {
      id: 3,
      title: '水电缴费',
      content: '每月 15 号查一下水电费',
      remindType: 'MONTHLY',
      remindTime: '10:00:00',
      dayOfMonth: 15,
      enabled: 1
    },
    {
      id: 4,
      title: '下午课程',
      content: '今天下午两点有防诈骗讲座',
      remindType: 'ONCE',
      remindTime: '14:00:00',
      nextTriggerTime: '2026-12-13 14:00:00',
      enabled: 1
    },
    {
      id: 5,
      title: '已过期一次性提醒',
      content: '不该调度',
      remindType: 'ONCE',
      remindTime: '08:00:00',
      nextTriggerTime: '2026-12-13 08:00:00',
      enabled: 1
    },
    {
      id: 6,
      title: '已关闭提醒',
      content: '不该调度',
      remindType: 'DAILY',
      remindTime: '18:00:00',
      enabled: 0
    }
  ], now)

  assert.equal(notifications.length, 4)
  assert.equal(notifications[0].id, toNativeNotificationId(1))
  assert.equal(notifications[0].id, NATIVE_REMINDER_ID_BASE + 1)
  assert.equal(notifications[0].channelId, NATIVE_REMINDER_CHANNEL_ID)
  assert.deepEqual(notifications[0].schedule, {
    on: { hour: 8, minute: 30 },
    repeats: true,
    allowWhileIdle: true
  })
  assert.deepEqual(notifications[1].schedule, {
    on: { weekday: 1, hour: 9, minute: 15 },
    repeats: true,
    allowWhileIdle: true
  })
  assert.deepEqual(notifications[2].schedule, {
    on: { day: 15, hour: 10, minute: 0 },
    repeats: true,
    allowWhileIdle: true
  })
  assert.equal(notifications[3].schedule.allowWhileIdle, true)
  assert.equal(notifications[3].schedule.at?.getHours(), 14)
  assert.equal(notifications[3].schedule.at?.getMinutes(), 0)
})
