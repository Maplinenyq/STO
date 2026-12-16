<template>
  <div ref="rootRef" class="canvas-bg" aria-hidden="true">
    <div class="canvas-grid"></div>

    <div class="orbit-stage" :style="stageStyle">
      <svg
        ref="orbitSvg"
        class="canvas-orbits"
        viewBox="0 0 1440 900"
        preserveAspectRatio="xMidYMid meet"
      >
      <defs>
        <linearGradient id="canvasOrbitStroke" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stop-color="#6d4aff" stop-opacity="0" />
          <stop offset="35%" stop-color="#6d4aff" stop-opacity="0.26" />
          <stop offset="65%" stop-color="#8fa9d8" stop-opacity="0.28" />
          <stop offset="100%" stop-color="#6d4aff" stop-opacity="0" />
        </linearGradient>
        <symbol id="ico-book" viewBox="0 0 24 24">
          <path d="M4 5.5A2.5 2.5 0 0 1 6.5 3H19v15H6.5A2.5 2.5 0 0 0 4 20.5V5.5Z" />
          <path d="M4 20.5A2.5 2.5 0 0 1 6.5 18H19" />
        </symbol>
        <symbol id="ico-pencil" viewBox="0 0 24 24">
          <path d="M4 20h4L19.5 8.5a2.1 2.1 0 0 0-3-3L5 17l-1 3Z" />
          <path d="m14.5 7.5 3 3" />
        </symbol>
        <symbol id="ico-bulb" viewBox="0 0 24 24">
          <path d="M9 18h6M10 21h4" />
          <path d="M12 3a6 6 0 0 0-3.5 10.9c.6.5.9 1.2.9 2V16h5.2v-.1c0-.8.3-1.5.9-2A6 6 0 0 0 12 3Z" />
        </symbol>
        <symbol id="ico-chat" viewBox="0 0 24 24">
          <path d="M20 12a7.5 7.5 0 0 1-10.8 6.7L4 20l1.3-4.6A7.5 7.5 0 1 1 20 12Z" />
          <path d="M8.5 12h.01M12 12h.01M15.5 12h.01" />
        </symbol>
        <symbol id="ico-code" viewBox="0 0 24 24">
          <path d="m8 8-4 4 4 4M16 8l4 4-4 4M13.5 5.5l-3 13" />
        </symbol>
        <symbol id="ico-atom" viewBox="0 0 24 24">
          <ellipse cx="12" cy="12" rx="9" ry="4" />
          <ellipse cx="12" cy="12" rx="9" ry="4" transform="rotate(60 12 12)" />
          <ellipse cx="12" cy="12" rx="9" ry="4" transform="rotate(120 12 12)" />
          <circle cx="12" cy="12" r="1.4" fill="currentColor" stroke="none" />
        </symbol>
        <symbol id="ico-cap" viewBox="0 0 24 24">
          <path d="M2.5 9 12 5l9.5 4L12 13 2.5 9Z" />
          <path d="M6 11v4.2c0 1.4 2.7 2.8 6 2.8s6-1.4 6-2.8V11" />
          <path d="M21.5 9v5" />
        </symbol>
        <symbol id="ico-play" viewBox="0 0 24 24">
          <circle cx="12" cy="12" r="9" />
          <path d="M10 8.5v7l6-3.5-6-3.5Z" />
        </symbol>
        <symbol id="ico-laptop" viewBox="0 0 24 24">
          <rect x="4" y="5" width="16" height="11" rx="2" />
          <path d="M2 19h20l-1.6-3H3.6L2 19Z" />
        </symbol>
        <symbol id="ico-monitor" viewBox="0 0 24 24">
          <rect x="3" y="4" width="18" height="12" rx="2" />
          <path d="M9 20h6M12 16v4" />
        </symbol>
        <symbol id="ico-chip" viewBox="0 0 24 24">
          <rect x="7" y="7" width="10" height="10" rx="2" />
          <path d="M10 3v4M14 3v4M10 17v4M14 17v4M3 10h4M3 14h4M17 10h4M17 14h4" />
        </symbol>
        <symbol id="ico-robot" viewBox="0 0 24 24">
          <rect x="5" y="8" width="14" height="11" rx="3" />
          <path d="M12 8V5M9 5h6" />
          <circle cx="9.5" cy="13" r="1" />
          <circle cx="14.5" cy="13" r="1" />
          <path d="M9.5 16h5" />
        </symbol>
        <symbol id="ico-calculator" viewBox="0 0 24 24">
          <rect x="5" y="3" width="14" height="18" rx="2" />
          <path d="M8 7h8" />
          <path d="M8 11h.01M12 11h.01M16 11h.01M8 14h.01M12 14h.01M16 14h.01M8 17h.01M12 17h.01M16 17h.01" />
        </symbol>
        <symbol id="ico-ruler" viewBox="0 0 24 24">
          <path d="M3 15 15 3l6 6L9 21l-6-6Z" />
          <path d="m7 11 2 2M10 8l2 2M13 5l2 2" />
        </symbol>
        <symbol id="ico-flask" viewBox="0 0 24 24">
          <path d="M9 3h6M10 3v5l-5 9a2 2 0 0 0 1.8 3h10.4A2 2 0 0 0 19 17l-5-9V3" />
          <path d="M7.5 14h9" />
        </symbol>
        <symbol id="ico-neural" viewBox="0 0 24 24">
          <circle cx="6" cy="6" r="2" />
          <circle cx="18" cy="6" r="2" />
          <circle cx="12" cy="12" r="2" />
          <circle cx="6" cy="18" r="2" />
          <circle cx="18" cy="18" r="2" />
          <path d="m7.6 7.4 2.8 3.2M16.4 7.4l-2.8 3.2M10.4 13.4l-2.8 3.2M13.6 13.4l2.8 3.2" />
        </symbol>
      </defs>

      <g v-for="(ring, ri) in orbitRings" :key="ri" :transform="`rotate(${ring.tilt} 720 450)`">
        <path
          :id="`cb-orbit-${ri}`"
          :d="ring.path"
          fill="none"
          stroke="url(#canvasOrbitStroke)"
          stroke-width="1.1"
          :stroke-dasharray="ring.dashed ? '5 7' : null"
        />
        <g
          v-for="(item, idx) in ring.nodes"
          :key="idx"
          class="orbit-node"
          :data-path="`cb-orbit-${ri}`"
          :data-duration="ring.duration"
          :data-offset="idx / ring.nodes.length"
          opacity="0"
        >
          <use
            class="orbit-node-icon"
            :href="`#${item.icon}`"
            x="-11"
            y="-11"
            width="22"
            height="22"
          />
        </g>
      </g>
      </svg>
    </div>

    <div v-if="decor" class="canvas-decor">
      <svg
        v-for="(item, idx) in decorIcons"
        :key="idx"
        class="decor-icon"
        :style="{
          left: item.left,
          top: item.top,
          width: `${item.size}px`,
          height: `${item.size}px`,
          opacity: item.opacity,
          transform: `rotate(${item.rotate}deg)`,
          animationDelay: item.delay
        }"
      >
        <use :href="`#${item.icon}`" />
      </svg>
    </div>
  </div>
</template>

<script setup>
import { nextTick, onBeforeUnmount, onMounted, reactive, ref } from 'vue'
import gsap from 'gsap'
import { MotionPathPlugin } from 'gsap/MotionPathPlugin'

gsap.registerPlugin(MotionPathPlugin)

const props = defineProps({
  decor: { type: Boolean, default: true },
  // 让轨道中心对准页面主内容，例如 '.composer'、'.form-wrap'
  anchor: { type: String, default: '' }
})

const rootRef = ref(null)
const orbitSvg = ref(null)
const stageStyle = reactive({ left: '50%', top: '50%' })

function updateCenter() {
  const root = rootRef.value
  if (!root) return
  const target = props.anchor ? document.querySelector(props.anchor) : null
  if (target) {
    const tr = target.getBoundingClientRect()
    const rr = root.getBoundingClientRect()
    stageStyle.left = `${tr.left - rr.left + tr.width / 2}px`
    stageStyle.top = `${tr.top - rr.top + tr.height / 2}px`
    return
  }
  stageStyle.left = '50%'
  stageStyle.top = '50%'
}

const orbitRings = [
  {
    path: 'M 120 450 a 600 230 0 1 0 1200 0 a 600 230 0 1 0 -1200 0',
    tilt: -6,
    duration: 44,
    dashed: false,
    nodes: [
      { icon: 'ico-book' },
      { icon: 'ico-bulb' },
      { icon: 'ico-chat' },
      { icon: 'ico-code' },
      { icon: 'ico-cap' },
      { icon: 'ico-play' }
    ]
  },
  {
    path: 'M 300 450 a 420 150 0 1 0 840 0 a 420 150 0 1 0 -840 0',
    tilt: 5,
    duration: 30,
    dashed: true,
    nodes: [
      { icon: 'ico-code' },
      { icon: 'ico-atom' },
      { icon: 'ico-pencil' },
      { icon: 'ico-cap' },
      { icon: 'ico-book' }
    ]
  },
  {
    path: 'M 470 450 a 250 95 0 1 0 500 0 a 250 95 0 1 0 -500 0',
    tilt: -2,
    duration: 20,
    dashed: false,
    nodes: [
      { icon: 'ico-chat' },
      { icon: 'ico-atom' },
      { icon: 'ico-bulb' },
      { icon: 'ico-play' }
    ]
  }
]

const decorIcons = [
  { icon: 'ico-laptop', left: '1.5%', top: '16%', size: 82, rotate: -8, opacity: 0.18, delay: '-1s' },
  { icon: 'ico-calculator', left: '5%', top: '76%', size: 54, rotate: 8, opacity: 0.2, delay: '-4s' },
  { icon: 'ico-ruler', left: '0.5%', top: '46%', size: 74, rotate: -14, opacity: 0.16, delay: '-7s' },
  { icon: 'ico-book', left: '14%', top: '89%', size: 52, rotate: 6, opacity: 0.2, delay: '-3s' },
  { icon: 'ico-chip', left: '43%', top: '2%', size: 64, rotate: -6, opacity: 0.16, delay: '-9s' },
  { icon: 'ico-robot', left: '93%', top: '5%', size: 66, rotate: 7, opacity: 0.18, delay: '-5s' },
  { icon: 'ico-monitor', left: '91%', top: '80%', size: 88, rotate: -5, opacity: 0.16, delay: '-11s' },
  { icon: 'ico-flask', left: '80%', top: '91%', size: 50, rotate: 10, opacity: 0.2, delay: '-6s' },
  { icon: 'ico-neural', left: '48%', top: '86%', size: 72, rotate: 0, opacity: 0.14, delay: '-8s' },
  { icon: 'ico-pencil', left: '30%', top: '5%', size: 44, rotate: -22, opacity: 0.2, delay: '-2s' },
  { icon: 'ico-atom', left: '68%', top: '8%', size: 46, rotate: 0, opacity: 0.16, delay: '-10s' },
  { icon: 'ico-chat', left: '96%', top: '44%', size: 44, rotate: 8, opacity: 0.18, delay: '-3s' }
]

let orbitCtx = null
const orbTweens = []
let reduceMotion = false

function initOrbits() {
  orbitCtx?.revert()
  orbitCtx = null
  orbTweens.length = 0
  const svg = orbitSvg.value
  if (!svg || reduceMotion) return
  orbitCtx = gsap.context(() => {
    svg.querySelectorAll('.orbit-node').forEach((node) => {
      const path = svg.querySelector(`#${node.dataset.path}`)
      if (!path) return
      const duration = Number(node.dataset.duration) || 30
      const offset = Number(node.dataset.offset) || 0
      const tl = gsap.timeline({ repeat: -1 })
      tl.to(node, {
        motionPath: { path, align: path, alignOrigin: [0.5, 0.5], autoRotate: false },
        duration,
        ease: 'none'
      }, -duration * offset)
      orbTweens.push(tl)
      gsap.to(node, { opacity: 0.9, duration: 0.8, delay: 0.3 })
    })
  })
  syncVisibility()
}

// 切到后台标签页时暂停轨道动画：省 CPU，也避免切回来时跳变
function syncVisibility() {
  if (reduceMotion) return
  orbTweens.forEach((tl) => (document.hidden ? tl.pause() : tl.resume()))
}

onMounted(() => {
  reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  nextTick(updateCenter)
  window.addEventListener('resize', updateCenter)
  document.addEventListener('visibilitychange', syncVisibility)
  initOrbits()
})

onBeforeUnmount(() => {
  window.removeEventListener('resize', updateCenter)
  document.removeEventListener('visibilitychange', syncVisibility)
  orbitCtx?.revert()
})
</script>

<style scoped>
.canvas-bg {
  position: absolute;
  inset: 0;
  z-index: 0;
  overflow: hidden;
  pointer-events: none;
  background:
    radial-gradient(1100px circle at 18% 10%, rgba(124, 92, 255, 0.16), transparent 55%),
    radial-gradient(900px circle at 84% 82%, rgba(56, 189, 248, 0.14), transparent 60%),
    linear-gradient(160deg, #f4f6fc 0%, #e9eef6 48%, #eef2fa 100%);
}

.canvas-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(to right, rgba(43, 74, 122, 0.05) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(43, 74, 122, 0.05) 1px, transparent 1px);
  background-size: 160px 160px;
}

.orbit-stage {
  position: absolute;
  width: 1440px;
  height: 900px;
  transform: translate(-50%, -50%);
}

.canvas-orbits {
  display: block;
  width: 100%;
  height: 100%;
}

.orbit-node {
  color: #6d4aff;
}
.orbit-node-icon {
  fill: none;
  stroke: currentColor;
  stroke-width: 1.7;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.canvas-decor {
  position: absolute;
  inset: 0;
  overflow: hidden;
}
.decor-icon {
  position: absolute;
  color: #6d4aff;
  fill: none;
  stroke: currentColor;
  stroke-width: 1.4;
  stroke-linecap: round;
  stroke-linejoin: round;
  animation: decor-float 16s ease-in-out infinite alternate;
}
@keyframes decor-float {
  from { translate: 0 0; }
  to { translate: 0 -10px; }
}

html[data-theme='dark'] .canvas-bg {
  background:
    radial-gradient(1100px circle at 18% 10%, rgba(124, 92, 255, 0.2), transparent 55%),
    radial-gradient(900px circle at 84% 82%, rgba(56, 189, 248, 0.12), transparent 60%),
    linear-gradient(160deg, #0a1120 0%, #0c1628 48%, #0a1120 100%);
}

html[data-theme='dark'] .canvas-grid {
  background-image:
    linear-gradient(to right, rgba(124, 92, 255, 0.07) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(124, 92, 255, 0.07) 1px, transparent 1px);
}

html[data-theme='dark'] .orbit-node,
html[data-theme='dark'] .decor-icon {
  color: var(--sto-primary-light);
}
</style>
