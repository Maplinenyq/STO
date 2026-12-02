<template>
  <div class="ambient" aria-hidden="true">
    <!-- 网格底纹：所有变体共用 -->
    <div class="ambient-grid"></div>

    <Transition name="bg-fade">
      <div :key="active" class="variant">
        <!-- ===== 极光：光斑 + 光带 + 椭圆轨道 + 浮空图标 ===== -->
        <template v-if="active === 'aurora'">
          <div class="aurora aurora-1"></div>
          <div class="aurora aurora-2"></div>
          <div class="aurora aurora-3"></div>

          <div class="light-sweep"></div>

          <svg class="orbits" viewBox="0 0 1440 900" preserveAspectRatio="xMidYMid slice">
            <defs>
              <linearGradient id="orbitStroke" x1="0" y1="0" x2="1" y2="1">
                <stop offset="0%" stop-color="#6d4aff" stop-opacity="0" />
                <stop offset="35%" stop-color="#6d4aff" stop-opacity="0.28" />
                <stop offset="65%" stop-color="#8fa9d8" stop-opacity="0.3" />
                <stop offset="100%" stop-color="#6d4aff" stop-opacity="0" />
              </linearGradient>
              <radialGradient id="dotGlow">
                <stop offset="0%" stop-color="#ffffff" stop-opacity="1" />
                <stop offset="45%" stop-color="#b9a7ff" stop-opacity="0.9" />
                <stop offset="100%" stop-color="#6d4aff" stop-opacity="0" />
              </radialGradient>
            </defs>

            <g transform="rotate(-7 720 430)">
              <path
                ref="pathA"
                d="M 100 430 a 620 200 0 1 0 1240 0 a 620 200 0 1 0 -1240 0"
                fill="none"
                stroke="url(#orbitStroke)"
                stroke-width="1.2"
              />
              <circle ref="dotA" r="9" fill="url(#dotGlow)" opacity="0" />
              <circle ref="coreA" r="2.4" fill="#fff" opacity="0" />
            </g>

            <g transform="rotate(5 740 400)">
              <path
                ref="pathB"
                d="M 310 400 a 430 140 0 1 0 860 0 a 430 140 0 1 0 -860 0"
                fill="none"
                stroke="url(#orbitStroke)"
                stroke-width="1"
                stroke-dasharray="5 7"
                opacity="0.75"
              />
              <circle ref="dotB" r="7" fill="url(#dotGlow)" opacity="0" />
              <circle ref="coreB" r="1.8" fill="#fff" opacity="0" />
            </g>
          </svg>

          <div class="float-icon icon-cube">
            <svg viewBox="0 0 48 48" fill="none">
              <path d="M24 5 41 14.5v19L24 43 7 33.5v-19L24 5Z" stroke="#8f74ff" stroke-width="2" stroke-linejoin="round" />
              <path d="M7 14.5 24 24l17-9.5M24 24v19" stroke="#b9a7ff" stroke-width="2" stroke-linejoin="round" />
            </svg>
          </div>

          <div class="float-icon icon-stripes">
            <svg viewBox="0 0 48 48" fill="none">
              <rect x="14" y="10" width="4" height="28" rx="2" fill="#6d4aff" opacity="0.55" />
              <rect x="22" y="10" width="4" height="28" rx="2" fill="#6d4aff" opacity="0.4" />
              <rect x="30" y="10" width="4" height="28" rx="2" fill="#6d4aff" opacity="0.25" />
            </svg>
          </div>

          <div class="float-icon icon-spark">
            <svg viewBox="0 0 48 48" fill="none">
              <path d="M27.8 5.2c.06-.07.18-.03.18.09L28 21l10.8-.03c.09 0 .13.1.08.17L20.2 42.8c-.06.07-.18.03-.18-.09L20 27l-10.8.03c-.09 0-.13-.1-.08-.17L27.8 5.2Z" stroke="#6d4aff" stroke-width="2.2" opacity="0.5" />
            </svg>
          </div>
        </template>

        <!-- ===== 流体：多层径向渐变缓慢融合 ===== -->
        <template v-else-if="active === 'mesh'">
          <div class="mesh mesh-1"></div>
          <div class="mesh mesh-2"></div>
          <div class="mesh mesh-3"></div>
          <div class="mesh mesh-4"></div>
        </template>

        <!-- ===== 粒子：光点自下而上漂浮 ===== -->
        <template v-else-if="active === 'particles'">
          <span
            v-for="(p, i) in particles"
            :key="i"
            class="particle"
            :style="{
              left: p.left,
              width: p.size + 'px',
              height: p.size + 'px',
              opacity: p.opacity,
              animationDelay: p.delay,
              animationDuration: p.duration
            }"
          ></span>
        </template>

        <!-- ===== 静态：只保留网格与极淡光晕 ===== -->
        <template v-else>
          <div class="static-glow"></div>
        </template>
      </div>
    </Transition>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import gsap from 'gsap'
import { MotionPathPlugin } from 'gsap/MotionPathPlugin'

gsap.registerPlugin(MotionPathPlugin)

const props = defineProps({
  // 传入多个变体时自动轮播；默认只保留极光，保证首页视觉不变
  variants: { type: Array, default: () => ['aurora'] },
  interval: { type: Number, default: 12000 }
})

const pathA = ref(null)
const pathB = ref(null)
const dotA = ref(null)
const dotB = ref(null)
const coreA = ref(null)
const coreB = ref(null)

const activeIndex = ref(0)
const active = computed(() => props.variants[activeIndex.value] || 'aurora')

let orbitCtx = null
let cycleTimer = null
let reduceMotion = false

const particles = Array.from({ length: 26 }, (_, i) => {
  const seed = (i * 9301 + 49297) % 233280
  const rnd = seed / 233280
  return {
    left: `${(rnd * 100).toFixed(2)}%`,
    size: 2 + (i % 4),
    delay: `${(rnd * 14).toFixed(2)}s`,
    duration: `${10 + (i % 7) * 2}s`,
    opacity: 0.22 + (i % 5) * 0.12
  }
})

function initOrbits() {
  destroyOrbits()
  if (!pathA.value || !pathB.value) return

  orbitCtx = gsap.context(() => {
    const runs = [
      { path: pathA.value, glow: dotA.value, core: coreA.value, duration: 26, delay: 0 },
      { path: pathB.value, glow: dotB.value, core: coreB.value, duration: 17, delay: 2.5 }
    ]

    runs.forEach(({ path, glow, core, duration, delay }) => {
      if (!path || !glow || !core) return

      gsap.to([glow, core], {
        duration,
        repeat: -1,
        ease: 'none',
        delay,
        motionPath: {
          path,
          align: path,
          alignOrigin: [0.5, 0.5],
          autoRotate: false
        }
      })

      gsap.fromTo(glow, { opacity: 0.55 }, { opacity: 1, duration: 2.2, repeat: -1, yoyo: true, ease: 'sine.inOut', delay })
      gsap.fromTo(core, { opacity: 0.7 }, { opacity: 1, duration: 1.6, repeat: -1, yoyo: true, ease: 'sine.inOut', delay })
    })
  })
}

function destroyOrbits() {
  orbitCtx?.revert()
  orbitCtx = null
}

watch(active, async (value) => {
  if (value === 'aurora' && !reduceMotion) {
    await nextTick()
    initOrbits()
  } else {
    destroyOrbits()
  }
})

onMounted(() => {
  reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches

  if (reduceMotion) {
    const staticIdx = props.variants.indexOf('static')
    activeIndex.value = staticIdx >= 0 ? staticIdx : 0
    return
  }

  if (active.value === 'aurora') initOrbits()

  if (props.variants.length > 1) {
    cycleTimer = setInterval(() => {
      activeIndex.value = (activeIndex.value + 1) % props.variants.length
    }, props.interval)
  }
})

onBeforeUnmount(() => {
  clearInterval(cycleTimer)
  destroyOrbits()
})
</script>

<style scoped>
.ambient {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
  z-index: 0;
}

.variant {
  position: absolute;
  inset: 0;
}

.bg-fade-enter-active,
.bg-fade-leave-active {
  transition: opacity 0.9s ease;
}
.bg-fade-enter-from,
.bg-fade-leave-to {
  opacity: 0;
}

/* ---------- 网格 ---------- */
.ambient-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(to right, rgba(43, 74, 122, 0.04) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(43, 74, 122, 0.04) 1px, transparent 1px);
  background-size: 160px 160px;
}

/* ---------- 极光 ---------- */
.aurora {
  position: absolute;
  border-radius: 50%;
  will-change: transform, opacity;
}
.aurora-1 {
  width: 780px;
  height: 780px;
  left: -18%;
  top: -26vh;
  background: radial-gradient(
    circle at 50% 50%,
    rgba(185, 167, 255, 0.42) 0%,
    rgba(185, 167, 255, 0.16) 38%,
    rgba(185, 167, 255, 0) 70%
  );
  animation: aurora-drift-1 26s ease-in-out infinite alternate;
}
.aurora-2 {
  width: 900px;
  height: 900px;
  right: -22%;
  top: -18vh;
  background: radial-gradient(
    circle at 50% 50%,
    rgba(160, 196, 240, 0.4) 0%,
    rgba(160, 196, 240, 0.14) 40%,
    rgba(160, 196, 240, 0) 72%
  );
  animation: aurora-drift-2 32s ease-in-out infinite alternate;
}
.aurora-3 {
  width: 720px;
  height: 720px;
  left: 22%;
  top: 52vh;
  background: radial-gradient(
    circle at 50% 50%,
    rgba(109, 74, 255, 0.2) 0%,
    rgba(109, 74, 255, 0.07) 42%,
    rgba(109, 74, 255, 0) 74%
  );
  animation: aurora-drift-3 38s ease-in-out infinite alternate;
}

@keyframes aurora-drift-1 {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
    opacity: 0.75;
  }
  50% {
    transform: translate3d(70px, 50px, 0) scale(1.12);
    opacity: 1;
  }
  100% {
    transform: translate3d(20px, 110px, 0) scale(1.04);
    opacity: 0.8;
  }
}
@keyframes aurora-drift-2 {
  0% {
    transform: translate3d(0, 0, 0) scale(1.05);
    opacity: 0.7;
  }
  50% {
    transform: translate3d(-80px, 70px, 0) scale(0.96);
    opacity: 1;
  }
  100% {
    transform: translate3d(-30px, 130px, 0) scale(1.08);
    opacity: 0.75;
  }
}
@keyframes aurora-drift-3 {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
    opacity: 0.6;
  }
  100% {
    transform: translate3d(-90px, -60px, 0) scale(1.16);
    opacity: 0.95;
  }
}

/* ---------- 横向光带 ---------- */
.light-sweep {
  position: absolute;
  left: -40%;
  top: 30vh;
  width: 180%;
  height: 320px;
  background: radial-gradient(
    ellipse at center,
    rgba(255, 255, 255, 0.5) 0%,
    rgba(214, 228, 248, 0.22) 32%,
    rgba(214, 228, 248, 0) 68%
  );
  animation: light-sweep 22s ease-in-out infinite alternate;
  will-change: transform, opacity;
}
@keyframes light-sweep {
  0% {
    transform: translate3d(-8%, 0, 0) scaleX(0.9);
    opacity: 0.35;
  }
  100% {
    transform: translate3d(10%, -40px, 0) scaleX(1.1);
    opacity: 0.8;
  }
}

/* ---------- 轨道 ---------- */
.orbits {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  width: 100%;
  height: 100vh;
}

/* ---------- 浮空图标 ---------- */
.float-icon {
  position: absolute;
  opacity: 0.55;
  will-change: transform;
}
.float-icon svg {
  display: block;
  width: 100%;
  height: 100%;
}
.icon-cube {
  width: 46px;
  height: 46px;
  left: 12%;
  top: 62vh;
  animation: float-a 11s ease-in-out infinite alternate;
}
.icon-stripes {
  width: 38px;
  height: 38px;
  right: 16%;
  top: 78vh;
  animation: float-b 14s ease-in-out infinite alternate;
}
.icon-spark {
  width: 26px;
  height: 26px;
  right: 24%;
  top: 22vh;
  animation: float-c 9s ease-in-out infinite alternate;
}

@keyframes float-a {
  0% {
    transform: translate3d(0, 0, 0) rotate(-4deg);
  }
  100% {
    transform: translate3d(14px, -26px, 0) rotate(6deg);
  }
}
@keyframes float-b {
  0% {
    transform: translate3d(0, 0, 0) rotate(3deg);
  }
  100% {
    transform: translate3d(-18px, -20px, 0) rotate(-7deg);
  }
}
@keyframes float-c {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  100% {
    transform: translate3d(8px, 18px, 0) scale(1.15);
  }
}

/* ---------- 流体变体 ---------- */
.mesh {
  position: absolute;
  border-radius: 50%;
  will-change: transform;
}
.mesh-1 {
  width: 1100px;
  height: 1100px;
  left: -25%;
  top: -35%;
  background: radial-gradient(circle at 50% 50%, rgba(139, 116, 255, 0.5) 0%, rgba(139, 116, 255, 0) 62%);
  animation: mesh-move-1 24s ease-in-out infinite alternate;
}
.mesh-2 {
  width: 1000px;
  height: 1000px;
  right: -28%;
  top: -20%;
  background: radial-gradient(circle at 50% 50%, rgba(120, 176, 255, 0.46) 0%, rgba(120, 176, 255, 0) 62%);
  animation: mesh-move-2 30s ease-in-out infinite alternate;
}
.mesh-3 {
  width: 900px;
  height: 900px;
  left: 18%;
  bottom: -40%;
  background: radial-gradient(circle at 50% 50%, rgba(214, 160, 255, 0.4) 0%, rgba(214, 160, 255, 0) 62%);
  animation: mesh-move-3 34s ease-in-out infinite alternate;
}
.mesh-4 {
  width: 620px;
  height: 620px;
  left: 42%;
  top: 18%;
  background: radial-gradient(circle at 50% 50%, rgba(255, 214, 240, 0.3) 0%, rgba(255, 214, 240, 0) 64%);
  animation: mesh-move-4 20s ease-in-out infinite alternate;
}

@keyframes mesh-move-1 {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  100% {
    transform: translate3d(120px, 90px, 0) scale(1.18);
  }
}
@keyframes mesh-move-2 {
  0% {
    transform: translate3d(0, 0, 0) scale(1.06);
  }
  100% {
    transform: translate3d(-120px, 110px, 0) scale(0.94);
  }
}
@keyframes mesh-move-3 {
  0% {
    transform: translate3d(0, 0, 0) scale(1);
  }
  100% {
    transform: translate3d(-90px, -80px, 0) scale(1.2);
  }
}
@keyframes mesh-move-4 {
  0% {
    transform: translate3d(0, 0, 0) scale(0.94);
  }
  100% {
    transform: translate3d(70px, -60px, 0) scale(1.14);
  }
}

/* ---------- 粒子变体 ---------- */
.particle {
  position: absolute;
  bottom: -10vh;
  border-radius: 50%;
  background: #8f74ff;
  box-shadow: 0 0 10px rgba(143, 116, 255, 0.85);
  animation-name: particle-rise;
  animation-timing-function: linear;
  animation-iteration-count: infinite;
  will-change: transform, opacity;
}
@keyframes particle-rise {
  0% {
    transform: translate3d(0, 0, 0) scale(0.7);
    opacity: 0;
  }
  12% {
    opacity: 1;
  }
  82% {
    opacity: 0.7;
  }
  100% {
    transform: translate3d(0, -118vh, 0) scale(1.2);
    opacity: 0;
  }
}

/* ---------- 静态变体 ---------- */
.static-glow {
  position: absolute;
  inset: 0;
  background: radial-gradient(
    ellipse at 30% 20%,
    rgba(185, 167, 255, 0.24) 0%,
    rgba(185, 167, 255, 0) 55%
  );
}

/* ---------- 响应式与无障碍 ---------- */
@media (max-width: 768px) {
  .float-icon {
    display: none;
  }
}

@media (prefers-reduced-motion: reduce) {
  .aurora,
  .light-sweep,
  .float-icon,
  .mesh,
  .particle {
    animation: none !important;
  }
  .bg-fade-enter-active,
  .bg-fade-leave-active {
    transition: none;
  }
}
</style>
