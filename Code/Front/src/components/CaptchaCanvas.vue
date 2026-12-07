<template>
  <div
    class="captcha"
    role="button"
    tabindex="0"
    :title="$t('common.refreshCaptcha')"
    @click="refresh"
    @keydown.enter.prevent="refresh"
  >
    <canvas ref="canvasRef" class="captcha-canvas"></canvas>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'

const props = defineProps({
  width: { type: Number, default: 108 },
  height: { type: Number, default: 44 },
  length: { type: Number, default: 4 }
})

const canvasRef = ref(null)
let currentCode = ''

// 去掉 0/O/1/I/L 等易混淆字符
const POOL = 'ABCDEFGHJKMNPQRSTUVWXYZ23456789'

function randomChar() {
  return POOL[Math.floor(Math.random() * POOL.length)]
}

function draw() {
  const canvas = canvasRef.value
  if (!canvas) return
  const dpr = window.devicePixelRatio || 1
  const w = props.width
  const h = props.height

  canvas.width = w * dpr
  canvas.height = h * dpr
  canvas.style.width = `${w}px`
  canvas.style.height = `${h}px`

  const ctx = canvas.getContext('2d')
  ctx.setTransform(dpr, 0, 0, dpr, 0, 0)
  ctx.clearRect(0, 0, w, h)

  // 底色：与表单输入框保持一致的浅色玻璃感
  const bg = ctx.createLinearGradient(0, 0, w, h)
  bg.addColorStop(0, 'rgba(240, 244, 252, 0.95)')
  bg.addColorStop(1, 'rgba(236, 230, 255, 0.95)')
  ctx.fillStyle = bg
  ctx.fillRect(0, 0, w, h)

  // 干扰线
  for (let i = 0; i < 3; i++) {
    ctx.beginPath()
    ctx.strokeStyle = `rgba(${109 + Math.random() * 60}, ${74 + Math.random() * 80}, 255, ${0.16 + Math.random() * 0.18})`
    ctx.lineWidth = 1
    ctx.moveTo(Math.random() * w, Math.random() * h)
    ctx.bezierCurveTo(
      Math.random() * w, Math.random() * h,
      Math.random() * w, Math.random() * h,
      Math.random() * w, Math.random() * h
    )
    ctx.stroke()
  }

  // 噪点
  for (let i = 0; i < 26; i++) {
    ctx.beginPath()
    ctx.fillStyle = `rgba(109, 74, 255, ${0.08 + Math.random() * 0.18})`
    ctx.arc(Math.random() * w, Math.random() * h, Math.random() * 1.2, 0, Math.PI * 2)
    ctx.fill()
  }

  // 字符
  const chars = currentCode.split('')
  const step = (w - 16) / chars.length
  chars.forEach((ch, i) => {
    ctx.save()
    const x = 12 + i * step + Math.random() * 4
    const y = h / 2 + 1 + (Math.random() - 0.5) * 5
    const angle = (Math.random() - 0.5) * 0.42
    ctx.translate(x, y)
    ctx.rotate(angle)
    ctx.font = `600 ${20 + Math.random() * 3}px "Segoe UI", system-ui, sans-serif`
    ctx.textAlign = 'center'
    ctx.textBaseline = 'middle'
    const colors = ['#5a3ae0', '#6d4aff', '#2f4c7a', '#8f74ff']
    ctx.fillStyle = colors[Math.floor(Math.random() * colors.length)]
    ctx.fillText(ch, 0, 0)
    ctx.restore()
  })
}

function refresh() {
  currentCode = Array.from({ length: props.length }, randomChar).join('')
  draw()
}

function validate(input) {
  return !!input && input.trim().toUpperCase() === currentCode
}

onMounted(() => {
  refresh()
  // 仅开发环境暴露，供本地自动化测试读取；生产构建时会被移除
  if (import.meta.env.DEV) {
    window.__stoCaptcha = () => currentCode
  }
})

defineExpose({ refresh, validate })
</script>

<style scoped>
.captcha {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  padding: 0;
  border-radius: 12px;
  overflow: hidden;
  cursor: pointer;
  border: 1px solid rgba(109, 74, 255, 0.18);
  background: rgba(240, 244, 252, 0.9);
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
  flex: none;
}
.captcha:hover {
  border-color: rgba(109, 74, 255, 0.42);
  box-shadow: 0 0 0 3px rgba(109, 74, 255, 0.1);
}
.captcha-canvas {
  display: block;
}
</style>
