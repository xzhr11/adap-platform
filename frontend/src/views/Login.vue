<template>
  <div class="login-page">
    <div class="bg">
      <img src="/media/theme/b3.jpg" alt="" />
    </div>
    <div class="veil"></div>

    <div class="login-inner">
      <div class="pitch">
        <div class="kicker">电动车 · 前视感知与碰撞预警</div>
        <h1>登录之后，<br />前方那一秒才真正开始被看见</h1>
        <ul class="pitch-points">
          <li>八类道路目标，识别、测距、分级一次完成</li>
          <li>预警按等级合并推送，不刷屏</li>
          <li>处置留痕进报表，事后能一条条翻回来</li>
        </ul>
      </div>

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
          <p class="form-sub">请使用系统分配的账号进入对应工作台</p>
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
            <span class="demo-role">普通用户，仅可查看自己的检测数据</span>
          </div>
        </div>

        <router-link class="back-home" to="/home">返回首页</router-link>
      </div>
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
  position: relative;
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px 24px;
  overflow: hidden;
  background: #10201f;
}
.bg {
  position: absolute;
  inset: 0;
}
.bg img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  animation: slow-zoom 28s ease-in-out infinite alternate;
}
@keyframes slow-zoom {
  from {
    transform: scale(1);
  }
  to {
    transform: scale(1.08);
  }
}
.veil {
  position: absolute;
  inset: 0;
  background: linear-gradient(100deg, rgba(8, 26, 24, 0.9) 0%, rgba(8, 26, 24, 0.7) 42%, rgba(8, 26, 24, 0.52) 66%, rgba(8, 26, 24, 0.66) 100%);
}

.login-inner {
  position: relative;
  z-index: 2;
  width: 100%;
  max-width: 700px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 32px;
}

/* 上方文案 */
.pitch {
  color: #fff;
  text-align: center;
  animation: rise 0.8s cubic-bezier(0.22, 0.61, 0.36, 1) both;
}
.kicker {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  letter-spacing: 1.2px;
  color: #b8d5d1;
  margin-bottom: 14px;
}
.kicker::before,
.kicker::after {
  content: '';
  width: 26px;
  height: 1px;
  background: rgba(184, 213, 209, 0.5);
}
.pitch h1 {
  font-size: 30px;
  line-height: 1.45;
  font-weight: 600;
  color: #fff;
  text-shadow: 0 2px 18px rgba(0, 0, 0, 0.35);
}
.pitch-points {
  list-style: none;
  margin: 16px 0 0;
  padding: 0;
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 6px 22px;
}
.pitch-points li {
  position: relative;
  padding-left: 13px;
  font-size: 12.5px;
  color: rgba(255, 255, 255, 0.78);
  white-space: nowrap;
}
.pitch-points li::before {
  content: '';
  position: absolute;
  left: 0;
  top: 7px;
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: #7fb8b2;
}

/* 右侧卡片 */
.login-card {
  width: 100%;
  max-width: 430px;
  background: #fff;
  border-radius: 14px;
  padding: 30px 30px 24px;
  box-shadow: 0 26px 60px rgba(0, 0, 0, 0.32);
  animation: rise 0.8s cubic-bezier(0.22, 0.61, 0.36, 1) 0.08s both;
}
@keyframes rise {
  from {
    opacity: 0;
    transform: translateY(22px);
  }
  to {
    opacity: 1;
    transform: none;
  }
}

.brand {
  display: flex;
  align-items: center;
  gap: 12px;
  padding-bottom: 18px;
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
.brand-text {
  min-width: 0;
}
.brand-title {
  font-size: 14.5px;
  font-weight: 600;
  color: var(--text);
}
.brand-sub {
  margin-top: 3px;
  font-size: 12px;
  color: var(--text-3);
}

.form-head {
  margin: 20px 0 16px;
}
.form-title {
  font-size: 18px;
}
.form-sub {
  margin-top: 6px;
  font-size: 12.5px;
  color: var(--text-3);
}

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
  margin-top: 20px;
  padding: 12px 14px;
  background: #f7f8f9;
  border: 1px solid var(--border);
  border-radius: 8px;
}
.demo-title {
  font-size: 12px;
  color: var(--text-3);
  margin-bottom: 6px;
}
.demo-row {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 4px 0;
}
.demo-row .mono {
  font-size: 12.5px;
  color: var(--text);
}
.demo-role {
  font-size: 11.5px;
  color: var(--text-3);
}

.back-home {
  display: block;
  margin-top: 14px;
  text-align: center;
  font-size: 12.5px;
  color: var(--text-3);
  text-decoration: none;
}
.back-home:hover {
  color: var(--primary);
}

/* 输入框聚焦态更明显 */
.login-card :deep(.input:focus) {
  border-color: var(--primary);
  box-shadow: 0 0 0 3px rgba(31, 111, 107, 0.1);
}

@media (max-width: 720px) {
  .login-page {
    padding: 28px 16px;
  }
  .login-inner {
    max-width: 440px;
    gap: 20px;
  }
  .pitch h1 {
    font-size: 21px;
  }
  .pitch-points {
    display: none;
  }
  .veil {
    background: linear-gradient(160deg, rgba(8, 26, 24, 0.88), rgba(8, 26, 24, 0.74));
  }
}
</style>
