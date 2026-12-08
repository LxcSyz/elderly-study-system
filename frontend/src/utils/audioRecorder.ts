/**
 * 录音兜底工具：系统语音识别不可用时，录一段音频并转成 16kHz 单声道 WAV，
 * 再交给后端本地 FunASR 识别。全部在本地完成，不依赖外部服务。
 */

export interface VoiceRecorder {
  /** 停止录音并返回原始音频 */
  stop(): Promise<Blob>
  /** 放弃本次录音 */
  cancel(): void
}

/** 开始录音，需先获得麦克风权限 */
export async function startVoiceRecording(): Promise<VoiceRecorder> {
  if (!navigator.mediaDevices?.getUserMedia || typeof MediaRecorder === 'undefined') {
    throw new Error('当前设备不支持录音')
  }
  const stream = await navigator.mediaDevices.getUserMedia({ audio: true })
  const mimeType = MediaRecorder.isTypeSupported('audio/webm;codecs=opus')
    ? 'audio/webm;codecs=opus'
    : MediaRecorder.isTypeSupported('audio/mp4')
      ? 'audio/mp4'
      : ''
  const recorder = mimeType ? new MediaRecorder(stream, { mimeType }) : new MediaRecorder(stream)
  const chunks: Blob[] = []
  recorder.ondataavailable = (event) => {
    if (event.data.size) chunks.push(event.data)
  }
  recorder.start()
  const release = () => stream.getTracks().forEach((track) => track.stop())
  return {
    stop: () => new Promise<Blob>((resolve, reject) => {
      recorder.onstop = () => {
        release()
        resolve(new Blob(chunks, { type: recorder.mimeType || 'audio/webm' }))
      }
      recorder.onerror = () => {
        release()
        reject(new Error('录音失败'))
      }
      recorder.stop()
    }),
    cancel: () => {
      try {
        recorder.stop()
      } catch (e) { /* 已停止时忽略 */ }
      release()
    }
  }
}

/** 把任意浏览器录音格式转成 16kHz 单声道 16bit WAV */
export async function toWav16k(blob: Blob): Promise<Blob> {
  const ctx = new AudioContext()
  try {
    const buffer = await ctx.decodeAudioData(await blob.arrayBuffer())
    const samples = resample(buffer.getChannelData(0), buffer.sampleRate, 16000)
    return encodeWav(samples, 16000)
  } finally {
    await ctx.close()
  }
}

/** 线性插值重采样 */
function resample(source: Float32Array, sourceRate: number, targetRate: number): Float32Array {
  if (sourceRate === targetRate) return source
  const ratio = sourceRate / targetRate
  const length = Math.floor(source.length / ratio)
  const result = new Float32Array(length)
  for (let i = 0; i < length; i++) {
    const pos = i * ratio
    const index = Math.floor(pos)
    const next = Math.min(index + 1, source.length - 1)
    result[i] = source[index] * (1 - (pos - index)) + source[next] * (pos - index)
  }
  return result
}

/** 写 44 字节 WAV 头并附上 PCM16 数据 */
function encodeWav(samples: Float32Array, sampleRate: number): Blob {
  const buffer = new ArrayBuffer(44 + samples.length * 2)
  const view = new DataView(buffer)
  const writeText = (offset: number, text: string) => {
    for (let i = 0; i < text.length; i++) view.setUint8(offset + i, text.charCodeAt(i))
  }
  writeText(0, 'RIFF')
  view.setUint32(4, 36 + samples.length * 2, true)
  writeText(8, 'WAVE')
  writeText(12, 'fmt ')
  view.setUint32(16, 16, true)
  view.setUint16(20, 1, true)
  view.setUint16(22, 1, true)
  view.setUint32(24, sampleRate, true)
  view.setUint32(28, sampleRate * 2, true)
  view.setUint16(32, 2, true)
  view.setUint16(34, 16, true)
  writeText(36, 'data')
  view.setUint32(40, samples.length * 2, true)
  let offset = 44
  for (let i = 0; i < samples.length; i++) {
    const s = Math.max(-1, Math.min(1, samples[i]))
    view.setInt16(offset, s < 0 ? s * 0x8000 : s * 0x7fff, true)
    offset += 2
  }
  return new Blob([buffer], { type: 'audio/wav' })
}
