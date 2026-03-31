<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="page-hero compact-hero">
      <div class="hero-eyebrow">Reservation Center</div>
      <h1 class="section-heading">预约中心</h1>
      <p class="section-subheading">
        先选择会议室和开始时间，再选择预约时长。系统会按 30 分钟为单位连续占用空闲时段，
        当前仅支持预约今天起未来 3 天内的时段。
      </p>
    </section>

    <el-card shadow="never">
      <template #header>
        <div>
          <h2 class="section-heading section-title">预约表单</h2>
          <p class="card-subtitle">把本次预约的关键信息一次选清楚即可。</p>
        </div>
      </template>

      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="reservation-form">
        <el-alert
          v-if="!currentUser"
          title="请先登录后再提交预约"
          type="warning"
          :closable="false"
          show-icon
          class="login-alert"
        />

        <div class="form-grid">
          <el-form-item label="当前用户">
            <el-input :model-value="currentUser ? currentUser.username : '未登录'" disabled />
          </el-form-item>

          <el-form-item label="会议室" prop="roomId">
            <el-select v-model="form.roomId" placeholder="请选择会议室" @change="handleRoomChange">
              <el-option
                v-for="item in roomOptions"
                :key="item.id"
                :label="`${item.name}（容量 ${item.capacity}）`"
                :value="item.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="开始时间" prop="timeSlotId">
            <el-select
              v-model="form.timeSlotId"
              placeholder="请先选择会议室"
              :disabled="!form.roomId"
              :loading="slotLoading"
              @change="handleTimeSlotChange"
            >
              <el-option
                v-for="slot in slotOptions"
                :key="slot.id"
                :label="formatDisplayTime(slot.startTime)"
                :value="slot.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="预约时长" prop="durationMinutes">
            <el-select
              v-model="form.durationMinutes"
              placeholder="请先选择开始时间"
              :disabled="!form.timeSlotId"
            >
              <el-option
                v-for="item in durationOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </div>

        <div class="form-actions">
          <el-button type="primary" :loading="submitting" @click="submitReservation">提交预约</el-button>
          <el-button @click="resetForm">重置</el-button>
        </div>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="toolbar-line toolbar-line--wrap">
          <div>
            <h2 class="section-heading section-title">可选开始时间</h2>
            <p class="card-subtitle">每一行代表一个 30 分钟起始时段。</p>
          </div>
          <div class="info-chip"><strong>时段数</strong> {{ slotOptions.length }}</div>
        </div>
      </template>

      <el-table :data="slotOptions" border v-loading="slotLoading">
        <el-table-column prop="id" label="时段 ID" width="100" />
        <el-table-column prop="startTime" label="开始时间" min-width="220" />
        <el-table-column prop="endTime" label="结束时间" min-width="220" />
        <el-table-column prop="status" label="状态" width="100" />
      </el-table>
    </el-card>

  </page-container>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { getRoomList, getTimeSlots } from '../api/room'
import { createReservation } from '../api/reservation'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'
import { useAppStore } from '../store'

const SLOT_MINUTES = 30
const route = useRoute()
const appStore = useAppStore()
const formRef = ref()

if (!appStore.user && localStorage.getItem('user')) {
  appStore.initializeFromStorage()
}

const roomOptions = ref([])
const slotOptions = ref([])
const slotLoading = ref(false)
const submitting = ref(false)

const form = reactive({
  roomId: null,
  timeSlotId: null,
  durationMinutes: 30
})

const currentUser = computed(() => appStore.user)
const durationOptions = computed(() => {
  if (!form.timeSlotId) {
    return []
  }

  const selectedSlot = slotOptions.value.find((slot) => slot.id === form.timeSlotId)
  if (!selectedSlot) {
    return []
  }

  const slotMap = new Map(slotOptions.value.map((slot) => [slot.startTime, slot]))
  const options = []
  let cursor = selectedSlot.startTime
  let duration = SLOT_MINUTES

  while (true) {
    const currentSlot = slotMap.get(cursor)
    if (!currentSlot) {
      break
    }
    options.push({
      value: duration,
      label: formatDuration(duration)
    })

    const cursorDate = new Date(cursor)
    cursorDate.setMinutes(cursorDate.getMinutes() + SLOT_MINUTES)
    cursor = formatDateTimeLocal(cursorDate)
    duration += SLOT_MINUTES
  }

  return options
})

const rules = {
  roomId: [{ required: true, message: '请选择会议室', trigger: 'change' }],
  timeSlotId: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  durationMinutes: [{ required: true, message: '请选择预约时长', trigger: 'change' }]
}

const loadRooms = async () => {
  try {
    const res = await getRoomList()
    roomOptions.value = res.data || []
  } catch (error) {
    ElMessage.error('会议室列表加载失败')
  }
}

const loadSlotsByRoom = async (roomId) => {
  if (!roomId) {
    slotOptions.value = []
    return
  }

  slotLoading.value = true
  try {
    const res = await getTimeSlots(roomId)
    slotOptions.value = res.data || []
  } catch (error) {
    ElMessage.error('空闲时段加载失败')
  } finally {
    slotLoading.value = false
  }
}

const handleRoomChange = async (roomId) => {
  form.timeSlotId = null
  form.durationMinutes = 30
  await loadSlotsByRoom(roomId)
}

const handleTimeSlotChange = (preferredDurationMinutes = null) => {
  const matchedOption = preferredDurationMinutes
    ? durationOptions.value.find((item) => item.value === preferredDurationMinutes)
    : null
  const firstOption = matchedOption || durationOptions.value[0]
  form.durationMinutes = firstOption ? firstOption.value : null
}

const submitReservation = async () => {
  if (!currentUser.value) {
    ElMessage.warning('请先登录后再预约')
    return
  }

  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const res = await createReservation({
      roomId: form.roomId,
      timeSlotId: form.timeSlotId,
      durationMinutes: form.durationMinutes
    })

    if (res.code === 200 && res.data) {
      ElMessage.success('预约提交成功')
      await loadSlotsByRoom(form.roomId)
      form.timeSlotId = null
      return
    }
    ElMessage.error(res.message || '预约提交失败')
  } catch (error) {
    ElMessage.error('预约提交失败，请稍后重试')
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formRef.value?.resetFields()
  slotOptions.value = []
  form.durationMinutes = 30
}

const formatDisplayTime = (dateTime) => {
  if (!dateTime) {
    return '-'
  }
  return String(dateTime).replace('T', ' ')
}

const formatDuration = (durationMinutes) => {
  const hours = Math.floor(durationMinutes / 60)
  const minutes = durationMinutes % 60

  if (!hours) {
    return `${minutes} 分钟`
  }
  if (!minutes) {
    return `${hours} 小时`
  }
  return `${hours} 小时 ${minutes} 分钟`
}

const formatDateTimeLocal = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')
  const second = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day}T${hour}:${minute}:${second}`
}

const applyPresetSelection = (preferredSlotId, preferredStartTime, preferredDurationMinutes) => {
  const matchedSlot = slotOptions.value.find((slot) => slot.id === preferredSlotId)
    || slotOptions.value.find((slot) => slot.startTime === preferredStartTime)

  if (!matchedSlot) {
    form.timeSlotId = null
    form.durationMinutes = null
    return
  }

  form.timeSlotId = matchedSlot.id
  handleTimeSlotChange(preferredDurationMinutes)
}

onMounted(async () => {
  await loadRooms()

  const presetRoomId = Number(route.query.roomId)
  const presetTimeSlotId = Number(route.query.timeSlotId)
  const presetStartTime = typeof route.query.startTime === 'string' ? route.query.startTime : ''
  const parsedDurationMinutes = Number(route.query.durationMinutes)
  const presetDurationMinutes = Number.isFinite(parsedDurationMinutes) && parsedDurationMinutes > 0
    ? parsedDurationMinutes
    : null
  if (presetRoomId) {
    form.roomId = presetRoomId
    await loadSlotsByRoom(presetRoomId)
    applyPresetSelection(presetTimeSlotId, presetStartTime, presetDurationMinutes)
  }
})
</script>

<style scoped>
.compact-hero {
  padding-top: 28px;
  padding-bottom: 28px;
}

.section-title {
  font-size: clamp(1.35rem, 1.1rem + 0.5vw, 1.8rem);
}

.reservation-form {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 16px;
}

.form-actions,
.table-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.login-alert {
  margin-bottom: 8px;
}

@media (max-width: 768px) {
  .form-grid {
    grid-template-columns: 1fr;
  }

  .form-actions {
    flex-direction: column;
  }
}
</style>
