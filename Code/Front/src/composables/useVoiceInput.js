import { computed, onBeforeUnmount, ref } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import { transcribeSpeech } from '@/api'

/**
 * 语音输入：录音 → 转 16kHz 单声道 WAV → 后端 Paraformer 转写。
 * @param {(text: string) => void} onText 识别成功后的回调，由调用方决定填入哪里
 */
export function useVoiceInput(onText) {
  const { t } = useI18n()
  const state = ref('idle') // idle | recording | recognizing
  const title = computed(() => {
    if (state.value === 'recording') return t('voice.stop')
    if (state.value === 'recognizing') return t('voice.recognizing')
    return t('voice.input')
  })

  let mediaStream = null
  let mediaRecorder = null
  let chunks = []
  let timer = null

  function pickMime() {
    const types = ['audio/webm;codecs=opus', 'audio/webm', 'audio/ogg;codecs=opus', 'audio/mp4']
    return types.find((type) => window.MediaRecorder?.isTypeSupported?.(type)) || ''
  }

  async function toggle() {
    if (state.value === 'recognizing') return
    if (state.value === 'recording') {
      stop()
      return
    }
    if (!navigator.mediaDevices?.getUserMedia || !window.MediaRecorder) {
      ElMessage.warning(t('voice.unsupported'))
      return
    }
    try {
      mediaStream = await navigator.mediaDevices.getUserMedia({
        audio: { channelCount: 1, echoCancellation: true, noiseSuppression: true }
      })
    } catch (e) {
      ElMessage.warning(t('voice.denied'))
      return
    }
    chunks = []
    const mimeType = pickMime()
    mediaRecorder = new MediaRecorder(mediaStream, mimeType ? { mimeType } : undefined)
    mediaRecorder.ondataavailable = (event) => {
      if (event.data.size) chunks.push(event.data)
    }
    mediaRecorder.onstop = upload
    mediaRecorder.start()
    state.value = 'recording'
    // 单次录音最长 60 秒，避免文件过大
    timer = setTimeout(stop, 60000)
  }

  function stop() {
    clearTimeout(timer)
    if (mediaRecorder && mediaRecorder.state !== 'inactive') {
      mediaRecorder.stop()
    }
    release()
  }

  function release() {
    mediaStream?.getTracks().forEach((track) => track.stop())
    mediaStream = null
  }

  async function upload() {
    const type = mediaRecorder?.mimeType || 'audio/webm'
    const blob = new Blob(chunks, { type })
    chunks = []
    mediaRecorder = null
    state.value = 'recognizing'
    try {
      const wav = await toWav16k(blob)
      const form = new FormData()
      form.append('file', wav, 'voice.wav')
      const res = await transcribeSpeech(form)
      const text = String(res.data?.text || '').trim()
      if (text) {
        onText(text)
      } else {
        ElMessage.info(t('voice.empty'))
      }
    } catch (e) {
      // 上传失败已由 request 拦截器统一提示
    } finally {
      state.value = 'idle'
    }
  }

  // 浏览器录音通常是 webm/opus，这里解码后重采样成 16kHz 单声道 WAV
  async function toWav16k(blob) {
    const buffer = await blob.arrayBuffer()
    const AudioCtx = window.AudioContext || window.webkitAudioContext
    const ctx = new AudioCtx()
    try {
      const audio = await ctx.decodeAudioData(buffer)
      return encodeWav(resampleTo16k(audio))
    } finally {
      ctx.close()
    }
  }

  function resampleTo16k(audio) {
    const targetRate = 16000
    const channels = audio.numberOfChannels
    const length = Math.max(1, Math.ceil(audio.duration * targetRate))
    const ratio = audio.sampleRate / targetRate
    const result = new Float32Array(length)
    for (let ch = 0; ch < channels; ch++) {
      const data = audio.getChannelData(ch)
      for (let i = 0; i < length; i++) {
        const pos = i * ratio
        const i0 = Math.floor(pos)
        const i1 = Math.min(i0 + 1, data.length - 1)
        const frac = pos - i0
        result[i] += (data[i0] + (data[i1] - data[i0]) * frac) / channels
      }
    }
    return result
  }

  function encodeWav(samples, sampleRate = 16000) {
    const buffer = new ArrayBuffer(44 + samples.length * 2)
    const view = new DataView(buffer)
    const writeString = (offset, text) => {
      for (let i = 0; i < text.length; i++) view.setUint8(offset + i, text.charCodeAt(i))
    }
    writeString(0, 'RIFF')
    view.setUint32(4, 36 + samples.length * 2, true)
    writeString(8, 'WAVE')
    writeString(12, 'fmt ')
    view.setUint32(16, 16, true)
    view.setUint16(20, 1, true)
    view.setUint16(22, 1, true)
    view.setUint32(24, sampleRate, true)
    view.setUint32(28, sampleRate * 2, true)
    view.setUint16(32, 2, true)
    view.setUint16(34, 16, true)
    writeString(36, 'data')
    view.setUint32(40, samples.length * 2, true)
    let offset = 44
    for (let i = 0; i < samples.length; i++, offset += 2) {
      const sample = Math.max(-1, Math.min(1, samples[i]))
      view.setInt16(offset, sample < 0 ? sample * 0x8000 : sample * 0x7fff, true)
    }
    return new Blob([view], { type: 'audio/wav' })
  }

  onBeforeUnmount(() => {
    clearTimeout(timer)
    if (mediaRecorder) {
      // 页面已卸载：只释放麦克风，不再上传识别结果
      mediaRecorder.onstop = null
      if (mediaRecorder.state !== 'inactive') mediaRecorder.stop()
      mediaRecorder = null
    }
    release()
  })

  return { state, title, toggle }
}
