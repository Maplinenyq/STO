<template>
  <BaseDialog
    :model-value="modelValue"
    :title="$t('account.title')"
    width="440px"
    @update:model-value="(value) => emit('update:modelValue', value)"
  >
    <div class="profile-card">
      <QAvatar :size="76" />
      <p class="profile-line">
        <span>{{ $t('account.username') }}{{ profileMeta.username || '-' }}</span>
        <span>{{ $t('account.phone') }}{{ profileMeta.phone || '-' }}</span>
        <span>{{ $t('account.role') }}{{ profileMeta.role === 'ADMIN' ? $t('common.admin') : $t('common.student') }}</span>
      </p>
    </div>
    <div class="form">
      <label class="form-item">
        <span class="form-label">{{ $t('account.name') }}</span>
        <el-input v-model="profileForm.realName" maxlength="32" :placeholder="$t('account.namePlaceholder')" />
      </label>
      <label class="form-item">
        <span class="form-label">{{ $t('account.email') }}</span>
        <el-input v-model="profileForm.email" maxlength="128" :placeholder="$t('account.emailPlaceholder')" />
      </label>
    </div>
    <template #footer>
      <button class="dialog-btn" type="button" @click="close">{{ $t('common.cancel') }}</button>
      <button class="dialog-btn dialog-btn--primary" type="button" :disabled="profileSaving" @click="saveProfile">
        {{ profileSaving ? $t('account.saving') : $t('account.save') }}
      </button>
    </template>
  </BaseDialog>
</template>

<script setup>
import { ref, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { ElMessage } from 'element-plus'
import BaseDialog from '@/components/BaseDialog.vue'
import QAvatar from '@/components/QAvatar.vue'
import { useUserStore } from '@/stores/user'
import { getUserInfo, updateProfile } from '@/api'

const props = defineProps({
  modelValue: { type: Boolean, default: false }
})
const emit = defineEmits(['update:modelValue'])
const { t } = useI18n()
const userStore = useUserStore()

const profileSaving = ref(false)
const profileMeta = ref({ username: '', phone: '', role: '' })
const profileForm = ref({ realName: '', email: '' })

// 打开弹窗时先用本地缓存回显，再异步拉取最新资料
watch(
  () => props.modelValue,
  (open) => {
    if (!open) return
    const cached = userStore.userInfo || {}
    profileMeta.value = {
      username: cached.username || '',
      phone: cached.phone || '',
      role: cached.role || ''
    }
    profileForm.value = { realName: cached.name || '', email: cached.email || '' }
    loadProfile()
  }
)

async function loadProfile() {
  try {
    const res = await getUserInfo()
    const data = res.data || {}
    profileMeta.value = {
      username: data.username || '',
      phone: data.phone || '',
      role: data.role || ''
    }
    profileForm.value = { realName: data.realName || '', email: data.email || '' }
  } catch (e) {
    // 拉取失败时沿用本地缓存资料
  }
}

async function saveProfile() {
  const realName = profileForm.value.realName.trim()
  if (!realName) {
    ElMessage.warning(t('account.nameRequired'))
    return
  }
  profileSaving.value = true
  try {
    const res = await updateProfile({ realName, email: profileForm.value.email.trim() })
    const data = res.data || {}
    userStore.applyProfile({
      username: data.username || profileMeta.value.username,
      name: data.realName || realName,
      role: data.role || profileMeta.value.role,
      phone: data.phone || '',
      email: data.email || ''
    })
    ElMessage.success(t('account.saved'))
    emit('update:modelValue', false)
  } catch (e) {
    // 错误提示由请求拦截器统一处理
  } finally {
    profileSaving.value = false
  }
}

function close() {
  emit('update:modelValue', false)
}
</script>

<style scoped>
/* 账号信息弹窗表单 */
.form {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.form-item {
  display: flex;
  flex-direction: column;
  gap: 7px;
  min-width: 0;
}

.form-label {
  font-size: 12.5px;
  color: var(--sto-text-secondary);
}

.profile-card {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 14px;
  margin-bottom: 20px;
  text-align: center;
}

.profile-line {
  margin: 0;
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: center;
  gap: 10px;
  font-size: 13px;
  color: var(--sto-text-secondary);
}

.form :deep(.el-input__wrapper) {
  min-height: 44px;
  padding: 0 14px;
  border-radius: 11px;
  background: rgba(246, 247, 251, 0.9);
  box-shadow: 0 0 0 1px rgba(22, 35, 59, 0.1) inset;
}

.form :deep(.el-input__inner) {
  font-size: 14px;
}

.form :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1.5px var(--sto-primary) inset;
}

html[data-theme='dark'] .form :deep(.el-input__wrapper) {
  background: rgba(255, 255, 255, 0.06);
  box-shadow: 0 0 0 1px rgba(255, 255, 255, 0.12) inset;
}

html[data-theme='dark'] .form :deep(.el-input__wrapper.is-focus) {
  background: rgba(255, 255, 255, 0.1);
}
</style>
