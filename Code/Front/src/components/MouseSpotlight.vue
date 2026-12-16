<template>
  <div v-if="!reduceMotion" class="mouse-spotlight" aria-hidden="true">
    <div ref="glowRef" class="mouse-spotlight__glow"></div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'

const reduceMotion = ref(false)
const glowRef = ref(null)

// 跟随光标：只写 CSS 变量 → transform 变化走 GPU 合成，不触发 paint
// 用 pageX/pageY 文档坐标：聚光层钉在文档顶部，滚动后光斑仍对准鼠标所在位置
function onMove(e) {
  const el = glowRef.value
  if (!el) return
  el.style.setProperty('--x', `${e.pageX}px`)
  el.style.setProperty('--y', `${e.pageY}px`)
}

onMounted(() => {
  reduceMotion.value = window.matchMedia('(prefers-reduced-motion: reduce)').matches
  if (reduceMotion.value) return
  window.addEventListener('pointermove', onMove, { passive: true })
})

onBeforeUnmount(() => {
  window.removeEventListener('pointermove', onMove)
})
</script>

<style scoped>
.mouse-spotlight {
  position: absolute;
  inset: 0;
  z-index: 0;
  pointer-events: none;
  overflow: hidden;
}

.mouse-spotlight__glow {
  position: absolute;
  top: 0;
  left: 0;
  width: 920px;
  height: 920px;
  --x: -9999px;
  --y: -9999px;
  transform: translate(var(--x), var(--y)) translate(-50%, -50%);
  will-change: transform;
  background: radial-gradient(
    circle,
    rgba(109, 74, 255, 0.14) 0%,
    rgba(109, 74, 255, 0) 70%
  );
}

/* 深色主题：提亮紫光，在深底上更明显 */
html[data-theme='dark'] .mouse-spotlight__glow {
  background: radial-gradient(
    circle,
    rgba(167, 139, 255, 0.18) 0%,
    rgba(167, 139, 255, 0) 70%
  );
}
</style>
