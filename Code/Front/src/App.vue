<template>
  <el-config-provider :locale="elLocale">
    <router-view v-slot="{ Component }">
      <transition name="page" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
    <!-- 阿优悬浮助手：课堂页已有对话面板，不重复展示 -->
    <AyouAssistant v-if="showAyou" />
  </el-config-provider>
</template>

<script setup>
import { computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { useRoute } from 'vue-router'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import en from 'element-plus/es/locale/lang/en'
import ja from 'element-plus/es/locale/lang/ja'
import AyouAssistant from '@/components/AyouAssistant.vue'
import { useAyou } from '@/composables/useAyou'

// 跟随应用语言切换 Element Plus 组件内部文案
const { locale, t } = useI18n()
const route = useRoute()
const elLocales = { 'zh-CN': zhCn, 'en-US': en, 'ja-JP': ja }
const elLocale = computed(() => elLocales[locale.value] || zhCn)
const { enabled: ayouEnabled } = useAyou()
const showAyou = computed(() => ayouEnabled.value
  && !route.path.startsWith('/classroom')
  && route.path !== '/login')

// 语言切换后同步刷新页面标题
watch(locale, () => {
  document.title = route.meta.titleKey
    ? t(route.meta.titleKey)
    : t('routeTitle.home')
})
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
