<template>
  <div class="placeholder">
    <h1>404</h1>
    <p>{{ $t('notFound.title') }}</p>
    <button class="back" type="button" @click="$router.push('/')">{{ $t('notFound.back') }}</button>
  </div>
</template>

<script setup>
// 404 占位页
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
  font-size: 64px;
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
