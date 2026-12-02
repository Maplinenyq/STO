<template>
  <div class="placeholder">
    <h1>课堂</h1>
    <p>课堂页开发中：课件浏览、流式问答（SSE）、数字人播报。</p>
    <button class="back" type="button" @click="$router.push('/')">返回首页</button>
  </div>
</template>

<script setup>
import { useRoute } from 'vue-router'
import { useClassroomStore } from '@/stores/classroom'

// 课堂占位：后续接入课程详情、课件页码、对话列表与 SSE 连接状态
const route = useRoute()
const classroomStore = useClassroomStore()
classroomStore.setCourse({ id: route.params.id })
</script>

<style scoped>
.placeholder {
  min-height: 100vh;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  gap: 12px;
  background: var(--sto-bg);
  color: var(--sto-text-dark);
}
.placeholder h1 {
  margin: 0;
  font-family: var(--sto-font-display);
}
.placeholder p {
  margin: 0;
  color: var(--sto-text-muted);
}
.back {
  margin-top: 8px;
  padding: 8px 20px;
  border: none;
  border-radius: var(--sto-radius-pill);
  background: var(--sto-primary);
  color: #fff;
  cursor: pointer;
  font-family: var(--sto-font);
}
</style>
