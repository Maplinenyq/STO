<template>
  <router-view v-slot="{ Component }">
    <transition name="page" mode="out-in">
      <component :is="Component" />
    </transition>
  </router-view>
</template>

<script setup>
// STO 前端根组件：路由出口统一在此渲染，页面级布局由各 view 自行组织。
</script>

<style>
.page-enter-active,
.page-leave-active {
  transition: opacity 0.26s ease, transform 0.26s ease;
}

.page-enter-from {
  opacity: 0;
  transform: translateY(10px) scale(0.996);
}

.page-leave-to {
  opacity: 0;
  transform: translateY(-6px) scale(0.998);
}

@media (prefers-reduced-motion: reduce) {
  .page-enter-active,
  .page-leave-active {
    transition: none;
  }
}
</style>
