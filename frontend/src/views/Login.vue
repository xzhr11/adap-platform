<template>
  <div class="login-page">
    <section class="intro">
      <div class="intro-inner">
        <div class="intro-tag">智能系统开发 · 期末作品</div>
        <h1 class="intro-title">电动车辅助驾驶<br />感知与预警平台</h1>
        <p class="intro-desc">
          面向园区电动车的前方目标感知系统：上传车载视角图片，由 YOLOv8 识别车辆、行人、非机动车与交通设施，
          结合单目测距与碰撞时间规则输出分级预警，并留存可追溯的检测与处置记录。
        </p>
        <ul class="intro-list">
          <li><span>01</span>前端目标检测：车辆 / 行人 / 非机动车 / 信号灯</li>
          <li><span>02</span>风险判定：单目测距 + TTC 碰撞时间分级</li>
          <li><span>03</span>业务闭环：检测记录 → 预警 → 处置 → 统计</li>
        </ul>
        <div class="intro-foot">Spring Boot · MyBatis · MySQL · Vue 3 · YOLOv8</div>
      </div>
    </section>

    <section class="form-side">
      <div class="form-box">
        <h2 class="form-title">账号登录</h2>
        <p class="form-sub">请使用系统分配的操作账号登录</p>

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
          <div class="demo-row"><span class="mono">admin / 123456</span><span class="muted">管理员，可管理用户与车辆档案</span></div>
          <div class="demo-row"><span class="mono">operator / 123456</span><span class="muted">操作员，仅可查看自己的检测任务</span></div>
        </div>
      </div>
    </section>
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
  background: #f4f5f7;
}
.intro {
  flex: 1.15;
  background: #1c4f4c;
  color: #eaf1f0;
  display: flex;
  align-items: center;
  padding: 56px 64px;
}
.intro-inner { max-width: 520px; }
.intro-tag {
  display: inline-block;
  padding: 3px 9px;
  border: 1px solid rgba(234, 241, 240, 0.32);
  border-radius: 3px;
  font-size: 12px;
  letter-spacing: 0.4px;
}
.intro-title {
  margin-top: 22px;
  font-size: 34px;
  line-height: 1.35;
  font-weight: 600;
  letter-spacing: 1px;
}
.intro-desc {
  margin-top: 18px;
  font-size: 14px;
  line-height: 1.85;
  color: rgba(234, 241, 240, 0.82);
}
.intro-list { list-style: none; padding: 0; margin: 28px 0 0; }
.intro-list li {
  display: flex;
  gap: 12px;
  align-items: baseline;
  font-size: 13.5px;
  color: rgba(234, 241, 240, 0.9);
  padding: 9px 0;
  border-bottom: 1px solid rgba(234, 241, 240, 0.12);
}
.intro-list span {
  font-family: var(--mono);
  font-size: 12px;
  color: rgba(234, 241, 240, 0.55);
}
.intro-foot {
  margin-top: 30px;
  font-size: 12px;
  color: rgba(234, 241, 240, 0.55);
  letter-spacing: 0.3px;
}

.form-side {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 40px;
}
.form-box {
  width: 100%;
  max-width: 360px;
}
.form-title { font-size: 20px; }
.form-sub { margin-top: 6px; font-size: 13px; color: var(--text-2); margin-bottom: 24px; }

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
  margin-top: 26px;
  padding-top: 16px;
  border-top: 1px solid var(--border);
}
.demo-title { font-size: 12px; color: var(--text-3); margin-bottom: 8px; }
.demo-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  font-size: 12px;
  padding: 3px 0;
}
.demo-row .mono { color: var(--text-2); }

@media (max-width: 960px) {
  .intro { display: none; }
}
</style>
