<template>
  <div ref="hostRef" class="ayou-live2d">
    <canvas ref="canvasRef" class="ayou-live2d-canvas" :class="{ ready }"></canvas>
    <!-- 加载态：柔和呼吸的渐变圆，替代静态占位图，避免刷新时看起来像坏图 -->
    <div v-if="!ready && !failed" class="ayou-live2d-loading" aria-hidden="true">
      <span class="ayou-live2d-ring"></span>
    </div>
    <!-- 仅当模型加载失败时才兜底显示静态头像 -->
    <img v-if="failed" class="ayou-live2d-fallback" :src="fallbackArt" alt="" @error="onImgError" />
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import fallbackArt from '@/assets/xiaofeng-avatar.jpg'

// Shizuku：Cubism 2 模型，自带眨眼参数与 tap_body 打招呼动作
const MODEL_URL = '/live2d/shizuku/shizuku.model.json'
const CORE_URL = '/live2d/live2d.min.js'
const IDLE_GROUP = 'idle'
const WAVE_GROUP = 'tap_body'
const PRIORITY_IDLE = 1
const PRIORITY_FORCE = 3

const hostRef = ref(null)
const canvasRef = ref(null)
const ready = ref(false)
const failed = ref(false)

let app = null
let model = null
let resizeObserver = null
let idleTimer = null
let destroyed = false
let pointerHandler = null

function loadScript(src, flag) {
  return new Promise((resolve, reject) => {
    const existing = document.querySelector(`script[${flag}]`)
    if (existing) return resolve()
    const script = document.createElement('script')
    script.src = src
    script.async = true
    script.setAttribute(flag, '1')
    script.onload = () => resolve()
    script.onerror = () => reject(new Error(`加载失败：${src}`))
    document.head.appendChild(script)
  })
}

// 胸像取景：按宽度铺开并只显示上部，底部身体自然裁掉
function layout() {
  const host = hostRef.value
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
  // 完整显示全身，四周留一点边距
  const scale = Math.min((width * 0.98) / bounds.width, (height * 0.98) / bounds.height)
  model.scale.set(scale)
  model.x = (width - bounds.width * scale) / 2 - bounds.x * scale
  // 整体下移一点：圆形球顶部区域窄，下移后头顶（双马尾）能完整露出，底部被裁掉一点无所谓
  model.y = (height - bounds.height * scale) / 2 - bounds.y * scale + 6
}

async function init() {
  try {
    // Cubism 2 运行时必须先于模型加载
    await loadScript(CORE_URL, 'data-live2d-cubism2')
    const PIXI = await import('pixi.js')
    window.PIXI = PIXI
    const { Live2DModel } = await import('pixi-live2d-display/cubism2')
    if (destroyed) return

    const host = hostRef.value
    app = new PIXI.Application({
      view: canvasRef.value,
      width: host.clientWidth || 150,
      height: host.clientHeight || 150,
      backgroundAlpha: 0,
      antialias: true,
      resolution: Math.min(window.devicePixelRatio || 1, 2),
      autoDensity: true
    })
    model = await Live2DModel.from(MODEL_URL, { autoInteract: false })
    if (destroyed) {
      model.destroy()
      return
    }
    app.stage.addChild(model)
    layout()
    ;[120, 350, 800].forEach((delay) => setTimeout(layout, delay))
    model.motion(IDLE_GROUP)
    idleTimer = setInterval(() => {
      if (model && !destroyed) model.motion(IDLE_GROUP)
    }, 9000)
    ready.value = true
    // 眼睛跟随鼠标：在页面任意位置移动光标都会看向光标
    pointerHandler = (event) => {
      const canvas = canvasRef.value
      if (!model || destroyed || !canvas) return
      const rect = canvas.getBoundingClientRect()
      model.focus(event.clientX - rect.left, event.clientY - rect.top)
    }
    document.addEventListener('pointermove', pointerHandler)
    resizeObserver = new ResizeObserver(layout)
    resizeObserver.observe(host)
  } catch (e) {
    console.error('[AyouLive2D] 初始化失败', e)
    failed.value = true
  }
}

// 悬停 / 聚焦 / 打开面板时播放打招呼动作
function wave() {
  if (!model || destroyed) return
  model.motion(WAVE_GROUP, undefined, PRIORITY_FORCE)
}

function onImgError(e) {
  e.target.style.display = 'none'
}

defineExpose({ wave })

onMounted(init)

onBeforeUnmount(() => {
  destroyed = true
  clearInterval(idleTimer)
  if (pointerHandler) document.removeEventListener('pointermove', pointerHandler)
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
.ayou-live2d {
  position: relative;
  width: 100%;
  height: 100%;
}

.ayou-live2d-canvas {
  width: 100%;
  height: 100%;
  display: block;
  opacity: 0;
  transition: opacity 0.45s ease;
}

.ayou-live2d-canvas.ready {
  opacity: 1;
}

.ayou-live2d-fallback {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: contain;
  object-position: center;
}

/* 加载态：透明底 + 转圈，颜色随主题区分 */
.ayou-live2d-loading {
  position: absolute;
  inset: 0;
  border-radius: 50%;
}

.ayou-live2d-ring {
  position: absolute;
  inset: 22%;
  border-radius: 50%;
  border: 3px solid rgba(124, 92, 255, 0.22);
  border-top-color: #7c5cff;
  animation: ayou-spin 1s linear infinite;
}

/* 深色主题：白色转圈 */
html[data-theme='dark'] .ayou-live2d-ring {
  border-color: rgba(255, 255, 255, 0.22);
  border-top-color: #ffffff;
}

@keyframes ayou-spin {
  to { transform: rotate(360deg); }
}

@media (prefers-reduced-motion: reduce) {
  .ayou-live2d-ring {
    animation: none;
  }
}
</style>
