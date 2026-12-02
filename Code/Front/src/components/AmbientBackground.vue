<template>
  <div class="ambient" aria-hidden="true">
    <!-- 网格底纹 -->
    <div class="ambient-grid"></div>

    <!-- 极光光斑：柔和径向渐变 + 缓慢漂移呼吸 -->
    <div class="aurora aurora-1"></div>
    <div class="aurora aurora-2"></div>
    <div class="aurora aurora-3"></div>

    <!-- 横向光带：缓慢左右扫过 -->
    <div class="light-sweep"></div>

    <!-- 轨道层 -->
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

      <!-- 外圈轨道 -->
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

      <!-- 内圈轨道 -->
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

    <!-- 浮空装饰图标 -->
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
  </div>
</template>

<script setup>
import { onMounted, onBeforeUnmount, ref } from 'vue'
import gsap from 'gsap'
import { MotionPathPlugin } from 'gsap/MotionPathPlugin'

gsap.registerPlugin(MotionPathPlugin)

const pathA = ref(null)
const pathB = ref(null)
const dotA = ref(null)
const dotB = ref(null)
const coreA = ref(null)
const coreB = ref(null)

let ctx = null
let reduceMotion = false

onMounted(() => {
  reduceMotion = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduceMotion) return

  ctx = gsap.context(() => {
    const runs = [
      { path: pathA.value, glow: dotA.value, core: coreA.value, duration: 26, delay: 0 },
      { path: pathB.value, glow: dotB.value, core: coreB.value, duration: 17, delay: 2.5 }
    ]

    runs.forEach(({ path, glow, core, duration, delay }) => {
      if (!path || !glow || !core) return

      // 光点沿轨道匀速运行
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

      // 加一点呼吸感，模拟光在流动
      gsap.fromTo(
        glow,
        { opacity: 0.55 },
        { opacity: 1, duration: 2.2, repeat: -1, yoyo: true, ease: 'sine.inOut', delay }
      )
      gsap.fromTo(
        core,
        { opacity: 0.7 },
        { opacity: 1, duration: 1.6, repeat: -1, yoyo: true, ease: 'sine.inOut', delay }
      )
    })
  })
})

onBeforeUnmount(() => {
  ctx?.revert()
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

/* 网格 */
.ambient-grid {
  position: absolute;
  inset: 0;
  background-image:
    linear-gradient(to right, rgba(43, 74, 122, 0.04) 1px, transparent 1px),
    linear-gradient(to bottom, rgba(43, 74, 122, 0.04) 1px, transparent 1px);
  background-size: 160px 160px;
}

/* 极光光斑 */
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

/* 横向光带 */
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

/* 轨道：只覆盖首屏高度，让椭圆正好框住 Hero */
.orbits {
  position: absolute;
  left: 0;
  right: 0;
  top: 0;
  width: 100%;
  height: 100vh;
}

/* 浮空图标 */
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

/* 小屏收敛：隐藏浮空图标，避免遮挡内容 */
@media (max-width: 768px) {
  .float-icon {
    display: none;
  }
}

/* 无障碍：减少动效时全部静止 */
@media (prefers-reduced-motion: reduce) {
  .aurora,
  .light-sweep,
  .float-icon {
    animation: none !important;
  }
}
</style>
