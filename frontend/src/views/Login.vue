<template>
  <div class="login-page">
    <div class="login-card">
      <div class="brand">
        <div class="brand-mark">AD</div>
        <div class="brand-text">
          <div class="brand-title">电动车辅助驾驶感知与预警平台</div>
          <div class="brand-sub">目标检测 · 风险分级 · 预警处置</div>
        </div>
      </div>

      <div class="form-head">
        <h2 class="form-title">账号登录</h2>
        <p class="form-sub">请使用系统分配的操作账号登录</p>
      </div>

      <form @submit.prevent="submit">
        <div class="field">
          <label class="field-label">登录账号</label>
          <input v-model.trim="form.username" class="input" :class="{ invalid: errors.username }"
                 placeholder="请输入账号" autocomplete="username" />
          <div v-if="errors.username" class="field-error">{{ errors.username }}</div>
        </div>

        <div class="field">
          <label class="field-label">登录密码</label>
          <input v-model="form.password" type="password" class="input" :class="{ invalid: errors.password }"
                 placeholder="请输入密码" autocomplete="current-password" />
          <div v-if="errors.password" class="field-error">{{ errors.password }}</div>
        </div>

        <div v-if="errorText" class="login-error">{{ errorText }}</div>

        <button class="btn btn-primary btn-block" type="submit" :disabled="loading">
          {{ loading ? '正在登录…' : '登录' }}
        </button>
      </form>

      <div class="demo-tip">
        <div class="demo-title">测试账号</div>
        <div class="demo-row">
          <span class="mono">admin / 123456</span>
          <span class="demo-role">管理员，可管理用户、车辆与设备</span>
        </div>
        <div class="demo-row">
          <span class="mono">operator / 123456</span>
          <span class="demo-role">操作员，仅可查看自己的检测任务</span>
        </div>
      </div>

      <div class="login-foot">登录后按角色显示可用功能</div>
    </div>
  </div>
</template>

<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { authApi } from '../api'
import { setToken, setUser } from '../api/request'

const router = useRouter()
const route = useRoute()

const form = reactive({ username: '', password: '' })
const errors = reactive({ username: '', password: '' })
const errorText = ref('')
const loading = ref(false)

function validate() {
  errors.username = form.username ? '' : '请输入账号'
  errors.password = form.password ? '' : '请输入密码'
  return !errors.username && !errors.password
}

async function submit() {
  errorText.value = ''
  if (!validate()) return
  loading.value = true
  try {
    const data = await authApi.login({ username: form.username, password: form.password })
    setToken(data.token)
    setUser(data.user)
    const redirect = route.query.redirect || '/dashboard'
    router.replace(redirect)
  } catch (e) {
    errorText.value = e.message || '登录失败'
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
  background-color: #eef0f3;
  background-image:
    repeating-linear-gradient(0deg, rgba(31, 111, 107, 0.045) 0 1px, transparent 1px 32px),
    repeating-linear-gradient(90deg, rgba(31, 111, 107, 0.045) 0 1px, transparent 1px 32px);
}
.login-card {
  width: 100%;
  max-width: 420px;
  background: #fff;
  border: 1px solid var(--border);
  border-radius: 8px;
  padding: 30px 30px 26px;
  box-shadow: 0 2px 10px rgba(21, 41, 40, 0.05);
}
.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 20px;
  border-bottom: 1px solid var(--border);
}
.brand-mark {
  width: 38px;
  height: 38px;
  flex: none;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 6px;
  background: var(--primary);
  color: #fff;
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.5px;
}
.brand-text { min-width: 0; }
.brand-title { font-size: 14.5px; font-weight: 600; color: var(--text-1); }
.brand-sub { margin-top: 3px; font-size: 12px; color: var(--text-3); }

.form-head { margin: 22px 0 20px; }
.form-title { font-size: 18px; }
.form-sub { margin-top: 6px; font-size: 12.5px; color: var(--text-2); }

.login-error {
  margin-bottom: 14px;
  padding: 8px 10px;
  border: 1px solid #f0d7d7;
  background: #fffafa;
  color: var(--high);
  border-radius: var(--radius);
  font-size: 12.5px;
}

.demo-tip {
  margin-top: 22px;
  padding: 12px 14px;
  background: #f7f8f9;
  border: 1px solid var(--border);
  border-radius: 6px;
}
.demo-title { font-size: 12px; color: var(--text-3); margin-bottom: 6px; }
.demo-row {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 4px 0;
}
.demo-row .mono { font-size: 12.5px; color: var(--text-1); }
.demo-role { font-size: 11.5px; color: var(--text-3); }
.login-foot {
  margin-top: 18px;
  text-align: center;
  font-size: 11.5px;
  color: var(--text-3);
}
</style>
