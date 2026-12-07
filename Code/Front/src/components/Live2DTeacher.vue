<template>
  <div class="live2d-host">
    <canvas ref="canvasRef" class="live2d-canvas"></canvas>
    <div v-if="!ready" class="live2d-fallback">
      <span class="fallback-orb">AI</span>
      <p>{{ failed ? '数字人加载失败，已使用占位形象' : '数字人加载中…' }}</p>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  speaking: { type: Boolean, default: false },
  modelUrl: { type: String, default: '/live2d/shizuku/shizuku.model.json' },
  // 展示方式：full=课堂全身；contain=卡片里完整显示（胸像/Q版）；bust=卡片里裁到上半身
  frame: { type: String, default: 'full' }
})

const canvasRef = ref(null)
const ready = ref(false)
const failed = ref(false)

let app = null
let model = null
let resizeObserver = null
let idleTimer = null
let destroyed = false

const CORE_URL = '/live2d/live2d.min.js'

function loadCore() {
  return new Promise((resolve, reject) => {
    if (window.Live2D) return resolve()
    const existing = document.querySelector('script[data-live2d-core]')
    if (existing) {
      existing.addEventListener('load', () => resolve())
      existing.addEventListener('error', () => reject(new Error('core load failed')))
      return
    }
    const script = document.createElement('script')
    script.src = CORE_URL
    script.async = true
    script.dataset.live2dCore = '1'
    script.onload = () => resolve()
    script.onerror = () => reject(new Error('core load failed'))
    document.head.appendChild(script)
  })
}

// 按容器大小缩放：默认全身底部对齐；卡片预览按宽度铺满并顶部对齐，形成半身像
function layout() {
  const host = canvasRef.value?.parentElement
  if (!host || !app || !model) return
  const width = host.clientWidth
  const height = host.clientHeight
  if (!width || !height) return
  app.renderer.resize(width, height)
  let bounds
  try {
    bounds = model.getLocalBounds()
  } catch (e) {
    return
  }
  if (!bounds || !bounds.width || !bounds.height) return

  if (props.frame === 'contain') {
    // 胸像 / Q 版：完整显示并居中，留出边距
    const scale = Math.min((width * 0.92) / bounds.width, (height * 0.92) / bounds.height)
    model.scale.set(scale)
    model.x = (width - bounds.width * scale) / 2 - bounds.x * scale
    model.y = (height - bounds.height * scale) / 2 - bounds.y * scale
    return
  }

  if (props.frame === 'bust') {
    // 全身模型：按宽度铺开并保证最多只露出顶部 70%，卡片底部裁掉腿部
    const scale = Math.max((width * 0.9) / bounds.width, height / (bounds.height * 0.7))
    model.scale.set(scale)
    model.x = (width - bounds.width * scale) / 2 - bounds.x * scale
    model.y = height * 0.08 - bounds.y * scale
    return
  }

  const scale = Math.min(width / bounds.width, height / bounds.height)
  model.scale.set(scale)
  model.x = (width - bounds.width * scale) / 2 - bounds.x * scale
  model.y = height - bounds.height * scale - bounds.y * scale
}

async function init() {
  try {
    await loadCore()
    const PIXI = await import('pixi.js')
    // pixi-live2d-display 内部会读取 window.PIXI
    window.PIXI = PIXI
    const { Live2DModel } = await import('pixi-live2d-display/cubism2')
    if (destroyed) return

    const host = canvasRef.value.parentElement
    app = new PIXI.Application({
      view: canvasRef.value,
      width: host.clientWidth || 360,
      height: host.clientHeight || 360,
      backgroundAlpha: 0,
      antialias: true,
      resolution: Math.min(window.devicePixelRatio || 1, 2),
      autoDensity: true
    })

    model = await Live2DModel.from(props.modelUrl, { autoInteract: false })
    if (destroyed) {
      model.destroy()
      return
    }
    app.stage.addChild(model)
    layout()
    ready.value = true
    // 模型首帧/容器布局完成后多次校正，防止尺寸未就绪时按原始大小渲染
    ;[120, 350, 800].forEach((delay) => setTimeout(layout, delay))

    model.motion('idle')
    idleTimer = setInterval(() => {
      if (model && !props.speaking) model.motion('idle')
    }, 9000)

    resizeObserver = new ResizeObserver(layout)
    resizeObserver.observe(host)
  } catch (e) {
    console.error('[Live2D] 初始化失败', e)
    failed.value = true
  }
}

watch(
  () => props.speaking,
  (speaking) => {
    if (!model || !speaking) return
    // 讲解时播一段待机动作，模拟“在说话”
    model.motion('idle')
  }
)

onMounted(init)

onBeforeUnmount(() => {
  destroyed = true
  clearInterval(idleTimer)
  resizeObserver?.disconnect()
  try {
    model?.destroy()
  } catch (e) {
    /* ignore */
  }
  try {
    app?.destroy(true)
  } catch (e) {
    /* ignore */
  }
})
</script>

<style scoped>
.live2d-host {
  position: relative;
  width: 100%;
  height: 100%;
  min-height: 0;
  display: grid;
  place-items: center;
}
.live2d-canvas {
  width: 100%;
  height: 100%;
  display: block;
}
.live2d-fallback {
  position: absolute;
  inset: 0;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 14px;
}
.fallback-orb {
  width: 104px;
  height: 104px;
  display: grid;
  place-items: center;
  border-radius: 50%;
  background: radial-gradient(circle at 32% 26%, #d6caff, #7c5cff 58%, #4b2cc9 100%);
  box-shadow: 0 20px 44px rgba(109, 74, 255, 0.34);
  color: #fff;
  font-size: 26px;
  font-weight: 700;
  letter-spacing: 0.08em;
  animation: breathing 4.2s ease-in-out infinite;
}
.live2d-fallback p {
  margin: 0;
  font-size: 11px;
  color: var(--sto-text-secondary);
}
@keyframes breathing {
  0%,
  100% {
    transform: scale(1);
  }
  50% {
    transform: scale(1.04);
  }
}
</style>
