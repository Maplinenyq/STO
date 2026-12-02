<template>
  <div class="placeholder">
    <h1>课程</h1>
    <p>课程列表页开发中：课程 / 班级 / 课件上传与管理。</p>
    <button class="back" type="button" @click="$router.push('/')">返回首页</button>
  </div>
</template>

<script setup>
// 课程列表占位：后续接入课程、班级、课件管理主链路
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
