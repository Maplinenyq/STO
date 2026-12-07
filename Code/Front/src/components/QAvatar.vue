<template>
  <span class="q-avatar" :style="{ width: size + 'px', height: size + 'px' }">
    <svg viewBox="0 0 64 64" role="img" :aria-label="isTeacher ? $t('common.teacherAvatar') : $t('common.studentAvatar')">
      <!-- 底色 -->
      <circle cx="32" cy="32" r="32" fill="#ede7ff" />

      <!-- 后发 -->
      <path d="M17 36c-1-11 5-19 15-19s16 8 15 19c0 3-1 5-2 7H19c-1-2-2-4-2-7Z" fill="#3b2f63" />

      <!-- 脸 -->
      <ellipse cx="32" cy="38" rx="12.5" ry="12.8" fill="#ffe1c9" />

      <!-- 耳朵 -->
      <circle cx="19.4" cy="37.5" r="2.6" fill="#ffd6b8" />
      <circle cx="44.6" cy="37.5" r="2.6" fill="#ffd6b8" />

      <!-- 前发 -->
      <path
        d="M19.5 33c0-9 5.4-14.6 12.5-14.6S44.5 24 44.5 33c-1.6-4-4.4-6.4-7.6-6.6-2.3 2.3-8.6 3.4-13 2.2-1.9 1.2-3.4 2.4-4.4 4.4Z"
        fill="#3b2f63"
      />

      <!-- 学士帽 -->
      <path d="M20.5 17.6 32 12.4l11.5 5.2L32 22.8 20.5 17.6Z" fill="#5a3fd0" />
      <path d="M26.4 20.6v5.1c0 1.9 11.2 1.9 11.2 0v-5.1" fill="#4a33b8" />
      <path d="M43.5 17.6v8.2" stroke="#8f74ff" stroke-width="1.3" stroke-linecap="round" />
      <circle cx="43.5" cy="26.6" r="1.7" fill="#8f74ff" />

      <!-- 眼睛 -->
      <ellipse cx="26.8" cy="37.4" rx="1.9" ry="2.3" fill="#2b2340" />
      <ellipse cx="37.2" cy="37.4" rx="1.9" ry="2.3" fill="#2b2340" />
      <circle cx="27.4" cy="36.7" r="0.65" fill="#ffffff" />
      <circle cx="37.8" cy="36.7" r="0.65" fill="#ffffff" />

      <!-- 教师形象：圆框眼镜 -->
      <g v-if="isTeacher" fill="none" stroke="#4a3a6b" stroke-width="1.15" opacity="0.85">
        <circle cx="26.8" cy="37.4" r="4.6" />
        <circle cx="37.2" cy="37.4" r="4.6" />
        <path d="M31.4 37.2h1.2" stroke-linecap="round" />
        <path d="M22.2 36.6c-1.4-.6-2.3-.4-3.2.1" stroke-linecap="round" />
        <path d="M41.8 36.6c1.4-.6 2.3-.4 3.2.1" stroke-linecap="round" />
      </g>

      <!-- 腮红 -->
      <ellipse cx="23.4" cy="42.4" rx="2.7" ry="1.7" fill="#ffb3b3" opacity="0.55" />
      <ellipse cx="40.6" cy="42.4" rx="2.7" ry="1.7" fill="#ffb3b3" opacity="0.55" />

      <!-- 微笑 -->
      <path d="M29.2 43.4c1.6 1.6 4 1.6 5.6 0" stroke="#bd6b5e" stroke-width="1.3" stroke-linecap="round" fill="none" />

      <!-- 衣领 -->
      <path d="M23.6 52.6 32 57.4l8.4-4.8" fill="#ffffff" />
      <path d="M29.4 56.2h5.2v4.4h-5.2z" fill="#6d4aff" opacity="0.85" />
    </svg>
  </span>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  size: { type: Number, default: 28 },
  variant: { type: String, default: 'student' }
})

const isTeacher = computed(() => props.variant === 'teacher')
</script>

<style scoped>
.q-avatar {
  display: inline-flex;
  flex: none;
  border-radius: 50%;
  overflow: hidden;
  background: #ede7ff;
  box-shadow: 0 0 0 1.5px rgba(109, 74, 255, 0.22);
}
.q-avatar svg {
  width: 100%;
  height: 100%;
  display: block;
}
</style>
