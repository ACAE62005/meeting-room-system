<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="login-shell">
      <el-card shadow="hover" class="login-card">
        <div class="login-head">
          <p class="login-kicker">Account Access</p>
          <h2>{{ mode === 'login' ? '用户登录' : '用户注册' }}</h2>
          <p>{{ mode === 'login' ? '登录后可提交预约并查看个人操作状态。' : '注册成功后可直接登录系统。' }}</p>
        </div>

        <el-segmented v-model="mode" :options="modeOptions" class="mode-switch" />

        <el-form ref="formRef" :model="form" :rules="currentRules" label-width="80px">
          <el-form-item label="用户名" prop="username">
            <el-input v-model="form.username" placeholder="请输入用户名" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input v-model="form.password" type="password" show-password placeholder="请输入密码" />
          </el-form-item>
          <el-form-item v-if="mode === 'register'" label="确认密码" prop="confirmPassword">
            <el-input v-model="form.confirmPassword" type="password" show-password placeholder="请再次输入密码" />
          </el-form-item>
          <el-form-item>
            <el-space>
              <el-button type="primary" :loading="loading" @click="handleSubmit">
                {{ mode === 'login' ? '登录' : '注册' }}
              </el-button>
              <el-button v-if="mode === 'login'" @click="fillDemoUser">填入演示账号</el-button>
            </el-space>
          </el-form-item>
        </el-form>

        <div v-if="mode === 'login'" class="demo-tip">
          演示账号：`teacher1 / 123456`、`student1 / 123456`、`admin / 123456`
        </div>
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

      ElMessage.success('注册成功，请登录')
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
.login-shell {
  display: flex;
  justify-content: center;
  padding: 36px 0;
}

.login-card {
  width: min(460px, 100%);
  border-radius: 18px;
}

.login-head {
  margin-bottom: 18px;
}

.login-head h2 {
  margin: 0 0 10px;
  font-size: 28px;
  color: #243447;
}

.login-head p {
  margin: 0;
  color: #667b90;
  line-height: 1.7;
}

.login-kicker {
  margin-bottom: 8px !important;
  font-size: 12px;
  letter-spacing: 1.3px;
  text-transform: uppercase;
  color: #4a7dad !important;
}

.mode-switch {
  margin-bottom: 18px;
}

.demo-tip {
  margin-top: 8px;
  font-size: 13px;
  color: #6a7e93;
}
</style>
