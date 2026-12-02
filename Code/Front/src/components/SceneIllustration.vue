<template>
  <div class="scene" aria-hidden="true">
    <svg class="scene-svg" viewBox="0 0 640 820" preserveAspectRatio="xMidYMid slice">
      <defs>
        <radialGradient id="scene-glow" cx="50%" cy="45%" r="55%">
          <stop offset="0%" stop-color="#ffffff" stop-opacity="0.26" />
          <stop offset="55%" stop-color="#ffffff" stop-opacity="0.07" />
          <stop offset="100%" stop-color="#ffffff" stop-opacity="0" />
        </radialGradient>
        <linearGradient id="scene-line" x1="0" y1="0" x2="1" y2="1">
          <stop offset="0%" stop-color="#ffffff" stop-opacity="0.06" />
          <stop offset="45%" stop-color="#ffffff" stop-opacity="0.34" />
          <stop offset="100%" stop-color="#ffffff" stop-opacity="0.06" />
        </linearGradient>
        <linearGradient id="scene-card" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stop-color="#ffffff" stop-opacity="0.18" />
          <stop offset="100%" stop-color="#ffffff" stop-opacity="0.06" />
        </linearGradient>
      </defs>

      <!-- 背景柔光 -->
      <circle cx="320" cy="380" r="330" fill="url(#scene-glow)" />

      <!-- 轨道 -->
      <g fill="none" stroke="url(#scene-line)" stroke-width="1.4">
        <ellipse cx="320" cy="380" rx="288" ry="150" transform="rotate(-12 320 380)" />
        <ellipse cx="320" cy="380" rx="228" ry="112" transform="rotate(8 320 380)" stroke-dasharray="4 9" />
      </g>

      <!-- 轨道光点 -->
      <circle cx="121" cy="311" r="13" fill="#ffffff" opacity="0.18" />
      <circle cx="121" cy="311" r="4" fill="#ffffff" opacity="0.95" />
      <circle cx="505" cy="452" r="9" fill="#ffffff" opacity="0.16" />
      <circle cx="505" cy="452" r="3" fill="#ffffff" opacity="0.9" />

      <!-- 中央讲台光台 -->
      <ellipse cx="320" cy="586" rx="196" ry="34" fill="#ffffff" opacity="0.08" />
      <ellipse cx="320" cy="586" rx="196" ry="34" fill="none" stroke="#ffffff" stroke-opacity="0.28" stroke-width="1.2" />

      <!-- 主屏：虚拟教师画面 -->
      <g class="float-slow">
        <rect x="196" y="250" width="248" height="176" rx="24" fill="url(#scene-card)" stroke="#ffffff" stroke-opacity="0.5" stroke-width="1.6" />
        <!-- 屏幕内部：抽象教师 -->
        <circle cx="320" cy="312" r="25" fill="none" stroke="#ffffff" stroke-opacity="0.82" stroke-width="2" />
        <path d="M279 386c6-20 21-31 41-31s35 11 41 31" fill="none" stroke="#ffffff" stroke-opacity="0.82" stroke-width="2" stroke-linecap="round" />
        <!-- 屏幕标题线 -->
        <path d="M262 400h116" stroke="#ffffff" stroke-opacity="0.32" stroke-width="1.4" stroke-linecap="round" />
        <!-- 屏幕角落标记 -->
        <path d="M214 274v-8h8M426 274v-8h-8M214 402v8h8M426 402v8h-8" stroke="#ffffff" stroke-opacity="0.55" stroke-width="1.6" stroke-linecap="round" />
      </g>

      <!-- 左上：课件卡片 -->
      <g class="float-a">
        <rect x="58" y="126" width="164" height="112" rx="18" fill="url(#scene-card)" stroke="#ffffff" stroke-opacity="0.42" stroke-width="1.4" transform="rotate(-7 140 182)" />
        <g transform="rotate(-7 140 182)" stroke="#ffffff" stroke-opacity="0.6" stroke-width="1.6" stroke-linecap="round">
          <path d="M82 164h74M82 184h96M82 204h58" />
        </g>
        <circle cx="78" cy="150" r="6" fill="#ffffff" opacity="0.5" />
      </g>

      <!-- 右上：播放卡片 -->
      <g class="float-b">
        <rect x="418" y="120" width="150" height="104" rx="18" fill="url(#scene-card)" stroke="#ffffff" stroke-opacity="0.42" stroke-width="1.4" />
        <circle cx="493" cy="172" r="21" fill="none" stroke="#ffffff" stroke-opacity="0.75" stroke-width="1.8" />
        <path d="M488 163l15 9-15 9z" fill="#ffffff" opacity="0.8" />
      </g>

      <!-- 左下：数据卡片 -->
      <g class="float-c">
        <rect x="72" y="470" width="164" height="112" rx="18" fill="url(#scene-card)" stroke="#ffffff" stroke-opacity="0.42" stroke-width="1.4" />
        <g fill="#ffffff" fill-opacity="0.62">
          <rect x="94" y="534" width="14" height="26" rx="4" />
          <rect x="118" y="520" width="14" height="40" rx="4" />
          <rect x="142" y="508" width="14" height="52" rx="4" />
          <rect x="166" y="492" width="14" height="68" rx="4" />
        </g>
        <path d="M92 486h56" stroke="#ffffff" stroke-opacity="0.45" stroke-width="1.6" stroke-linecap="round" />
      </g>

      <!-- 右下：对话气泡 -->
      <g class="float-d">
        <rect x="408" y="500" width="160" height="86" rx="20" fill="url(#scene-card)" stroke="#ffffff" stroke-opacity="0.42" stroke-width="1.4" />
        <path d="M448 586l-6 18 22-18z" fill="#ffffff" fill-opacity="0.14" />
        <g fill="#ffffff" fill-opacity="0.7">
          <circle cx="458" cy="543" r="4" />
          <circle cx="488" cy="543" r="4" />
          <circle cx="518" cy="543" r="4" />
        </g>
        <path d="M458 566h48" stroke="#ffffff" stroke-opacity="0.3" stroke-width="1.6" stroke-linecap="round" />
      </g>

      <!-- 装饰十字与点 -->
      <g stroke="#ffffff" stroke-opacity="0.42" stroke-width="1.4" stroke-linecap="round">
        <path d="M352 96v18M343 105h18" />
        <path d="M118 632v14M111 639h14" />
        <path d="M552 640v12M546 646h12" />
      </g>
      <g fill="#ffffff" fill-opacity="0.35">
        <circle cx="480" cy="252" r="3" />
        <circle cx="166" cy="418" r="3" />
        <circle cx="560" cy="350" r="4" />
        <circle cx="96" cy="330" r="2.5" />
      </g>
    </svg>
  </div>
</template>

<script setup>
// 左侧纯代码绘制的主题场景：虚拟教师屏幕 + 课件 / 播放 / 数据 / 对话 四张浮卡。
// 全部使用白色半透明描边，叠在面板的紫色渐变上，无需外部图片资源。
</script>

<style scoped>
.scene {
  position: absolute;
  inset: 0;
  overflow: hidden;
  pointer-events: none;
}
.scene-svg {
  width: 100%;
  height: 100%;
  display: block;
}

.float-a,
.float-b,
.float-c,
.float-d,
.float-slow {
  transform-box: fill-box;
  transform-origin: center;
  will-change: transform;
}
.float-a {
  animation: scene-float-a 13s ease-in-out infinite alternate;
}
.float-b {
  animation: scene-float-b 16s ease-in-out infinite alternate;
}
.float-c {
  animation: scene-float-c 15s ease-in-out infinite alternate;
}
.float-d {
  animation: scene-float-d 18s ease-in-out infinite alternate;
}
.float-slow {
  animation: scene-float-a 22s ease-in-out infinite alternate;
}

@keyframes scene-float-a {
  0% {
    transform: translate3d(0, 0, 0);
  }
  100% {
    transform: translate3d(6px, -16px, 0);
  }
}
@keyframes scene-float-b {
  0% {
    transform: translate3d(0, 0, 0);
  }
  100% {
    transform: translate3d(-10px, 14px, 0);
  }
}
@keyframes scene-float-c {
  0% {
    transform: translate3d(0, 0, 0);
  }
  100% {
    transform: translate3d(8px, 12px, 0);
  }
}
@keyframes scene-float-d {
  0% {
    transform: translate3d(0, 0, 0);
  }
  100% {
    transform: translate3d(-8px, -12px, 0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .float-a,
  .float-b,
  .float-c,
  .float-d,
  .float-slow {
    animation: none;
  }
}
</style>
