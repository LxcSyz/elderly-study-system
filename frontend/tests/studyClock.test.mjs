import test from 'node:test'
import assert from 'node:assert/strict'
import { createStudyClock } from '../src/utils/studyClock.ts'

test('counts playback while visible, excluding pause and background time', () => {
  let time = 0
  const clock = createStudyClock(() => time)
  clock.setVisible(true)
  clock.setPlaying(true)
  time += 60000
  clock.setPlaying(false)
  time += 300000
  assert.equal(clock.minutes(), 1)
  clock.setPlaying(true)
  clock.setVisible(false)
  time += 300000
  clock.setVisible(true)
  time += 60000
  assert.equal(clock.minutes(), 2)
})

test('reading expires after inactivity and background time is excluded', () => {
  let time = 0
  const clock = createStudyClock(() => time)
  clock.setVisible(true)
  clock.read()
  time += 300000
  assert.equal(clock.minutes(), 1)
  clock.read()
  time += 30000
  clock.setVisible(false)
  time += 300000
  clock.setVisible(true)
  assert.equal(clock.minutes(), 1)
  clock.read()
  time += 30000
  assert.equal(clock.minutes(), 2)
})
