<template>
  <div class="live2d-host">
    <canvas ref="canvasRef" class="live2d-canvas"></canvas>
    <div v-if="!ready" class="live2d-fallback">
      <span class="fallback-orb">
        AI
        <span class="fallback-ring" aria-hidden="true"></span>
      </span>
      <p>{{ failed ? $t('classroom.live2dFailed') : $t('classroom.live2dLoading') }}</p>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'

const props = defineProps({
  speaking: { type: Boolean, default: false },
  modelUrl: { type: String, default: '/live2d/shizuku/shizuku.model.json' },
  // 展示方式：full=课堂全身；contain=卡片里完整显示（胸像/Q版）；bust=卡片里裁到上半身
  frame: { type: String, default: 'full' },
  // 延迟初始化（毫秒）：卡片列表错峰加载，避免多张大纹理模型同时初始化互相挤占
  initDelay: { type: Number, default: 0 }
})

const canvasRef = ref(null)
const ready = ref(false)
const failed = ref(false)

let app = null
let model = null
let resizeObserver = null
let idleTimer = null
let initTimer = null
let destroyed = false

const CUBISM2_CORE = '/live2d/live2d.min.js'
const CUBISM4_CORE = '/live2d/live2dcubismcore.min.js'

// Cubism 4 模型以 .model3.json 结尾，运行时核心与加载入口都不同
function isCubism4Url(url) {
  return url.endsWith('.model3.json')
}

let idleGroup = null

// 兼容 Cubism 2 的 idle 与 Cubism 4 的 Idle 组名，取模型实际声明的一组
// haru_greeter 等模型的组名是空字符串，用 ?? 保留空串，调用处以 !== null 判断
function resolveIdleGroup(m) {
  const motions = m?.internalModel?.settings?.motions || {}
  const names = Object.keys(motions)
  return ['idle', 'Idle'].find((g) => motions[g]) ?? names[0] ?? null
}

function loadCore(url, flag, readyCheck) {
  return new Promise((resolve, reject) => {
    if (readyCheck()) return resolve()
    const existing = document.querySelector(`script[data-live2d-core="${flag}"]`)
    if (existing) {
      // 脚本已在加载中：轮询就绪标志，避免错过已错过的 load 事件
      const timer = setInterval(() => {
        if (readyCheck()) {
          clearInterval(timer)
          resolve()
        }
      }, 100)
      setTimeout(() => {
        clearInterval(timer)
        reject(new Error('core load timeout'))
      }, 10000)
      return
    }
    const script = document.createElement('script')
    script.src = url
    script.async = true
    script.dataset.live2dCore = flag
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
    const cubism4 = isCubism4Url(props.modelUrl)
    const readyCheck = () => (cubism4 ? !!window.Live2DCubismCore : !!window.Live2D)
    await loadCore(cubism4 ? CUBISM4_CORE : CUBISM2_CORE, cubism4 ? 'cubism4' : 'cubism2', readyCheck)
    const PIXI = await import('pixi.js')
    // pixi-live2d-display 内部会读取 window.PIXI
    window.PIXI = PIXI
    // import() 参数必须是静态字符串字面量，Vite 才能正确转换；三元表达式会导致浏览器裸模块名解析失败
    const { Live2DModel } = await (cubism4
      ? import('pixi-live2d-display/cubism4')
      : import('pixi-live2d-display/cubism2'))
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

    idleGroup = resolveIdleGroup(model)
    if (idleGroup !== null) model.motion(idleGroup)
    idleTimer = setInterval(() => {
      if (model && !props.speaking && idleGroup !== null) model.motion(idleGroup)
    }, 9000)

    resizeObserver = new ResizeObserver(layout)
    resizeObserver.observe(host)
  } catch (e) {
    console.error('[Live2D] 初始化失败', e)
    failed.value = true
  }
}

onBeforeUnmount(() => {
  destroyed = true
  clearTimeout(initTimer)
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

watch(
  () => props.speaking,
  (speaking) => {
    if (!model || !speaking) return
    // 讲解时播一段待机动作，模拟“在说话”
    if (idleGroup !== null) model.motion(idleGroup)
  }
)

onMounted(() => {
  if (props.initDelay > 0) {
    initTimer = setTimeout(() => {
      if (!destroyed) init()
    }, props.initDelay)
  } else {
    init()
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
  position: relative;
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
  animation: breathing 2.6s ease-in-out infinite;
}
/* 加载旋转环：模型就绪前的过渡提示 */
.fallback-ring {
  position: absolute;
  inset: -11px;
  border-radius: 50%;
  border: 2.5px solid transparent;
  border-top-color: rgba(255, 255, 255, 0.9);
  border-right-color: rgba(255, 255, 255, 0.4);
  animation: fallback-spin 0.9s linear infinite;
}
@keyframes fallback-spin {
  to {
    transform: rotate(360deg);
  }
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
@media (prefers-reduced-motion: reduce) {
  .fallback-ring,
  .fallback-orb {
    animation: none;
  }
}
</style>
