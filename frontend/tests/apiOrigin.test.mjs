import test from 'node:test'
import assert from 'node:assert/strict'
import {
  normalizeServerOriginInput,
  resolveApiOrigin,
  resolveMediaUrl,
  resolveRuntimeApiOrigin
} from '../src/utils/api-origin.ts'

test('web uses same-origin and native requires an explicit server', () => {
  assert.equal(resolveApiOrigin('', false), '')
  assert.throws(() => resolveApiOrigin('', true), /VITE_API_BASE/)
  assert.equal(resolveApiOrigin('https://study.example.com/', true), 'https://study.example.com')
})
test('rejects credentials, non-http URLs and accidental api path duplication', () => {
  for (const value of ['https://user:password@example.com', 'file:///test', 'https://example.com/api', 'https://example.com?secret=x']) {
    assert.throws(() => resolveApiOrigin(value, false))
  }
})
test('normalizes user server origin input and rejects invalid values', () => {
  assert.equal(normalizeServerOriginInput('192.168.1.10:8081'), 'http://192.168.1.10:8081')
  assert.equal(normalizeServerOriginInput(' http://192.168.1.10:8081/ '), 'http://192.168.1.10:8081')
  assert.equal(normalizeServerOriginInput('https://study.example.com///'), 'https://study.example.com')
  for (const bad of ['', '   ', 'http://192.168.1.10:8081/api', 'file:///etc/passwd', 'https://u:p@example.com']) {
    assert.throws(() => normalizeServerOriginInput(bad))
  }
})
test('runtime api origin prefers valid stored override on native and ignores it on web', () => {
  assert.equal(
    resolveRuntimeApiOrigin({ envBase: 'http://172.16.216.72:8081', storedBase: 'http://192.168.1.9:8081', native: true }),
    'http://192.168.1.9:8081'
  )
  assert.equal(
    resolveRuntimeApiOrigin({ envBase: 'http://172.16.216.72:8081', storedBase: 'not-a-valid-url', native: true }),
    'http://172.16.216.72:8081'
  )
  assert.equal(
    resolveRuntimeApiOrigin({ envBase: '', storedBase: 'http://192.168.1.9:8081', native: false }),
    ''
  )
})
test('mediaUrl keeps bundled voice previews local while prefixing backend uploads', () => {
  assert.equal(
    resolveMediaUrl('/voice-previews/edge_dongbei.mp3', 'http://192.168.123.114:8081'),
    './voice-previews/edge_dongbei.mp3'
  )
  assert.equal(
    resolveMediaUrl('/tutorials/course-1.png', 'http://192.168.123.114:8081'),
    './tutorials/course-1.png'
  )
  assert.equal(
    resolveMediaUrl('/uploads/tts/demo.mp3', 'http://192.168.123.114:8081'),
    'http://192.168.123.114:8081/uploads/tts/demo.mp3'
  )
  assert.equal(
    resolveMediaUrl('https://cdn.example.com/a.mp3', 'http://192.168.123.114:8081'),
    'https://cdn.example.com/a.mp3'
  )
})
