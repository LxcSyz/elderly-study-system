import test from 'node:test'
import assert from 'node:assert/strict'
import { canAccessAdminPage, isManagementRole, managementHome } from '../src/utils/adminAccess.ts'

test('course managers land on courses and can only enter their management pages', () => {
  assert.equal(isManagementRole('course_manager'), true)
  assert.equal(managementHome('course_manager'), '/admin/courses')
  for (const path of ['/admin/courses', '/admin/categories', '/admin/spark-tasks']) {
    assert.equal(canAccessAdminPage('course_manager', path), true)
  }
  for (const path of ['/admin/users', '/admin/roles', '/admin/settings', '/admin/dashboard', '/admin/tts-audio']) {
    assert.equal(canAccessAdminPage('course_manager', path), false)
    assert.equal(canAccessAdminPage('admin', path), true)
    assert.equal(canAccessAdminPage('user', path), false)
  }
})
