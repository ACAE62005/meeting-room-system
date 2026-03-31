<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="login-layout">
      <div class="page-hero login-hero">
        <div class="hero-eyebrow">Account Center</div>
        <h1 class="section-heading">登录后即可发起预约、查看记录并进入管理流程</h1>
        <p class="section-subheading">
          面向教师、学生和管理员统一提供账号入口。注册后可直接登录，预约记录会在个人中心区域实时更新。
        </p>

        <div class="login-highlights">
          <article v-for="item in highlights" :key="item.title" class="highlight-card">
            <h3>{{ item.title }}</h3>
            <p>{{ item.desc }}</p>
          </article>
        </div>

        <div class="demo-panel">
          <span class="demo-panel__title">演示账号</span>
          <div class="chip-list">
            <div class="info-chip"><strong>teacher1</strong> / 123456</div>
            <div class="info-chip"><strong>student1</strong> / 123456</div>
            <div class="info-chip"><strong>admin</strong> / 123456</div>
          </div>
        </div>
      </div>

      <el-card shadow="never" class="login-card">
        <div class="login-head">
          <div class="hero-eyebrow login-eyebrow">{{ mode === 'login' ? '欢迎回来' : '创建账号' }}</div>
          <h2>{{ mode === 'login' ? '用户登录' : '用户注册' }}</h2>
          <p>
            {{ mode === 'login'
              ? '登录后可提交预约、查看个人预约状态，并根据角色进入不同功能区。'
              : '注册完成后即可切换到登录状态，进入会议室推荐与预约流程。' }}
          </p>
        </div>

        <el-segmented v-model="mode" :options="modeOptions" class="mode-switch" />

        <el-form ref="formRef" :model="form" :rules="currentRules" label-position="top" class="login-form">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" />
          </el-form-item>

          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
          </el-form-item>

          <el-form-item v-if="mode === 'register'" label="确认密码" prop="confirmPassword">
            <el-input
              v-model="form.confirmPassword"
              type="password"
              show-password
              placeholder="请再次输入密码"
            />
          </el-form-item>

          <div class="login-actions">
            <el-button type="primary" :loading="loading" @click="handleSubmit">
              {{ mode === 'login' ? '登录系统' : '注册账号' }}
            </el-button>
            <el-button v-if="mode === 'login'" @click="fillDemoUser">填入演示账号</el-button>
          </div>
        </el-form>

        <p class="login-tip">
          {{ mode === 'login' ? '忘记密码可联系管理员重置。' : '用户名长度 3-32 位，密码长度 6-64 位。' }}
        </p>
      </el-card>
    </section>
  </page-container>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { login, register } from '../api/user'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'
import { useAppStore } from '../store'

const route = useRoute()
const router = useRouter()
const appStore = useAppStore()
const formRef = ref()
const loading = ref(false)
const mode = ref('login')

const modeOptions = [
  { label: '登录', value: 'login' },
  { label: '注册', value: 'register' }
]

const highlights = [
  {
    title: '统一身份入口',
    desc: '教师、学生和管理员均通过同一账号体系进入系统，角色能力清晰区分。'
  },
  {
    title: '预约状态同步',
    desc: '登录后可直接查看个人预约记录、取消记录和后续处理状态。'
  },
  {
    title: '流程衔接顺畅',
    desc: '当访问受保护页面时，系统会自动带上重定向地址，登录后返回原页面。'
  }
]

const form = reactive({
  username: '',
  password: '',
  confirmPassword: ''
})

const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerRules = {
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 32, message: '用户名长度需在 3-32 位之间', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 64, message: '密码长度需在 6-64 位之间', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    {
      validator: (_rule, value, callback) => {
        if (value !== form.password) {
          callback(new Error('两次输入的密码不一致'))
          return
        }
        callback()
      },
      trigger: 'blur'
    }
  ]
}

const currentRules = computed(() => (mode.value === 'login' ? loginRules : registerRules))

const handleSubmit = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  loading.value = true
  try {
    if (mode.value === 'register') {
      const registerRes = await register({
        username: form.username,
        password: form.password
      })

      if (registerRes.code !== 200) {
        ElMessage.error(registerRes.message || '注册失败')
        return
      }

      ElMessage.success('注册成功，请使用新账号登录')
      mode.value = 'login'
      form.confirmPassword = ''
      return
    }

    const res = await login({
      username: form.username,
      password: form.password
    })

    if (res.code !== 200 || !res.data?.token) {
      ElMessage.error(res.message || '登录失败')
      return
    }

    appStore.setToken(res.data.token)
    appStore.setUser(res.data.user || null)
    ElMessage.success('登录成功')

    const redirect = typeof route.query.redirect === 'string' && route.query.redirect ? route.query.redirect : '/'
    router.push(redirect)
  } finally {
    loading.value = false
  }
}

const fillDemoUser = () => {
  form.username = 'teacher1'
  form.password = '123456'
  form.confirmPassword = ''
}
</script>

<style scoped>
.login-layout {
  display: grid;
  grid-template-columns: minmax(0, 1.18fr) minmax(360px, 460px);
  gap: 18px;
  align-items: stretch;
}

.login-hero {
  height: 100%;
}

.login-highlights {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(180px, 1fr));
  gap: 14px;
  margin-top: 26px;
}

.highlight-card {
  padding: 18px;
  border-radius: 20px;
  background: rgba(255, 255, 255, 0.72);
  border: 1px solid rgba(24, 81, 137, 0.08);
}

.highlight-card h3 {
  margin: 0 0 10px;
  font-size: 1rem;
}

.highlight-card p,
.demo-panel__title,
.login-head p,
.login-tip {
  color: var(--text-sub);
  line-height: 1.75;
}

.demo-panel {
  margin-top: 24px;
  padding: 18px;
  border-radius: 20px;
  background: rgba(15, 39, 66, 0.05);
}

.demo-panel__title {
  display: block;
  margin-bottom: 12px;
  font-size: 0.92rem;
  font-weight: 700;
}

.login-card {
  align-self: center;
}

.login-head h2 {
  margin: 0 0 10px;
  font-size: 2rem;
  letter-spacing: -0.03em;
}

.login-head p {
  margin: 0;
}

.login-eyebrow {
  margin-bottom: 10px;
}

.mode-switch {
  width: 100%;
  margin: 24px 0 20px;
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.login-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  margin-top: 12px;
}

.login-tip {
  margin: 18px 0 0;
  font-size: 0.92rem;
}

@media (max-width: 1024px) {
  .login-layout {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 768px) {
  .login-actions {
    flex-direction: column;
  }
}
</style>
