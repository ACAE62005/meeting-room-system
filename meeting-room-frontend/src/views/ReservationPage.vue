<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="reservation-intro">
      <h2 class="section-heading">预约中心</h2>
      <p class="section-subheading">选择会议室和空闲时段后提交预约，系统会自动更新时段占用状态。</p>
    </section>

    <el-space direction="vertical" fill :size="14" style="width: 100%">
      <el-card shadow="never">
        <template #header>
          <div class="card-title">预约表单</div>
        </template>

        <el-form ref="formRef" :model="form" :rules="rules" label-width="110px" class="reservation-form">
          <el-alert
            v-if="!currentUser"
            title="请先登录后再提交预约"
            type="warning"
            :closable="false"
            show-icon
            class="login-alert"
          />

          <el-form-item label="当前用户">
            <el-input :model-value="currentUser ? currentUser.username : '未登录'" disabled />
          </el-form-item>

          <el-form-item label="会议室" prop="roomId">
            <el-select v-model="form.roomId" placeholder="请选择会议室" @change="handleRoomChange">
              <el-option
                v-for="item in roomOptions"
                :key="item.id"
                :label="`${item.name} (容量: ${item.capacity})`"
                :value="item.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="时间段" prop="timeSlotId">
            <el-select
              v-model="form.timeSlotId"
              placeholder="请先选择会议室"
              :disabled="!form.roomId"
              :loading="slotLoading"
            >
              <el-option
                v-for="slot in slotOptions"
                :key="slot.id"
                :label="`${slot.startTime} ~ ${slot.endTime}`"
                :value="slot.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item>
            <el-button type="primary" :loading="submitting" @click="submitReservation">提交预约</el-button>
            <el-button @click="resetForm">重置</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="card-title">当前会议室可用时段</div>
        </template>

        <el-table :data="slotOptions" border v-loading="slotLoading">
          <el-table-column prop="id" label="时段 ID" width="100" />
          <el-table-column prop="startTime" label="开始时间" min-width="220" />
          <el-table-column prop="endTime" label="结束时间" min-width="220" />
          <el-table-column prop="status" label="状态" width="100" />
        </el-table>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="card-header">
            <div class="card-title">我的预约记录</div>
            <el-button
              v-if="currentUser"
              text
              type="primary"
              :loading="recordLoading"
              @click="loadMyReservations"
            >
              刷新记录
            </el-button>
          </div>
        </template>

        <el-empty v-if="!currentUser" description="登录后可查看个人预约记录" />

        <el-table
          v-else
          :data="myReservations"
          border
          v-loading="recordLoading"
          empty-text="当前账号暂无预约记录"
        >
          <el-table-column prop="roomName" label="会议室" min-width="180" />
          <el-table-column prop="roomLocation" label="位置" min-width="180" />
          <el-table-column label="预约时段" min-width="260">
            <template #default="{ row }">
              {{ formatRange(row.startTime, row.endTime) }}
            </template>
          </el-table-column>
          <el-table-column prop="status" label="状态" width="120">
            <template #default="{ row }">
              <el-tag :type="statusTagType(row.status)">
                {{ statusText(row.status) }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="createTime" label="创建时间" min-width="180" />
          <el-table-column label="操作" width="180">
            <template #default="{ row }">
              <el-button
                link
                type="danger"
                :disabled="row.status === 'CANCELLED'"
                @click="handleCancel(row)"
              >
                取消预约
              </el-button>
              <el-button
                link
                type="danger"
                :disabled="row.status !== 'CANCELLED'"
                @click="handleDeleteRecord(row)"
              >
                删除记录
              </el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-space>
  </page-container>
</template>

<script setup>
import { computed, onMounted, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useRoute } from 'vue-router'
import { getRoomList, getTimeSlots } from '../api/room'
import { cancelReservation, createReservation, deleteReservationRecord, getMyReservations } from '../api/reservation'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'
import { useAppStore } from '../store'

const route = useRoute()
const appStore = useAppStore()
const formRef = ref()

if (!appStore.user && localStorage.getItem('user')) {
  appStore.initializeFromStorage()
}

const roomOptions = ref([])
const slotOptions = ref([])
const myReservations = ref([])
const slotLoading = ref(false)
const submitting = ref(false)
const recordLoading = ref(false)

const form = reactive({
  roomId: null,
  timeSlotId: null
})

const currentUser = computed(() => appStore.user)

const rules = {
  roomId: [{ required: true, message: '请选择会议室', trigger: 'change' }],
  timeSlotId: [{ required: true, message: '请选择时间段', trigger: 'change' }]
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

const loadMyReservations = async () => {
  if (!currentUser.value) {
    myReservations.value = []
    return
  }

  recordLoading.value = true
  try {
    const res = await getMyReservations()
    myReservations.value = res.data || []
  } catch (error) {
    ElMessage.error('预约记录加载失败')
  } finally {
    recordLoading.value = false
  }
}

const handleRoomChange = async (roomId) => {
  form.timeSlotId = null
  await loadSlotsByRoom(roomId)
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
      timeSlotId: form.timeSlotId
    })

    if (res.code === 200 && res.data) {
      ElMessage.success('预约提交成功')
      await loadSlotsByRoom(form.roomId)
      await loadMyReservations()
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
}

const formatRange = (startTime, endTime) => {
  if (!startTime || !endTime) {
    return '-'
  }
  return `${String(startTime).replace('T', ' ')} 至 ${String(endTime).replace('T', ' ')}`
}

const statusTagType = (status) => {
  if (status === 'CONFIRMED') return 'success'
  if (status === 'PENDING') return 'warning'
  return 'info'
}

const statusText = (status) => {
  if (status === 'CONFIRMED') return '已确认'
  if (status === 'PENDING') return '待处理'
  return '已取消'
}

const handleCancel = async (row) => {
  const confirmed = await ElMessageBox.confirm(
    `确定取消会议室“${row.roomName}”的预约吗？`,
    '取消确认',
    { type: 'warning' }
  ).catch(() => false)

  if (!confirmed) return

  try {
    const res = await cancelReservation(row.id)
    if (res.code === 200 && res.data) {
      ElMessage.success('预约已取消')
      await loadMyReservations()
      if (form.roomId) {
        await loadSlotsByRoom(form.roomId)
      }
      return
    }
    await loadMyReservations()
    ElMessage.error(res.message || '取消预约失败')
  } catch (error) {
    await loadMyReservations()
    ElMessage.error('取消预约失败')
  }
}

const handleDeleteRecord = async (row) => {
  const confirmed = await ElMessageBox.confirm(
    `确定删除会议室“${row.roomName}”的这条预约记录吗？删除后将无法恢复。`,
    '删除确认',
    { type: 'warning' }
  ).catch(() => false)

  if (!confirmed) return

  try {
    const res = await deleteReservationRecord(row.id)
    if (res.code === 200 && res.data) {
      ElMessage.success('预约记录已删除')
      await loadMyReservations()
      return
    }
    await loadMyReservations()
    ElMessage.error(res.message || '删除记录失败')
  } catch (error) {
    await loadMyReservations()
    ElMessage.error('删除记录失败')
  }
}

onMounted(async () => {
  await loadRooms()

  const presetRoomId = Number(route.query.roomId)
  const presetTimeSlotId = Number(route.query.timeSlotId)
  if (presetRoomId) {
    form.roomId = presetRoomId
    await loadSlotsByRoom(presetRoomId)
    if (presetTimeSlotId && slotOptions.value.some((slot) => slot.id === presetTimeSlotId)) {
      form.timeSlotId = presetTimeSlotId
    }
  }
})

watch(
  () => currentUser.value?.id,
  async () => {
    await loadMyReservations()
  },
  { immediate: true }
)
</script>

<style scoped>
.reservation-intro {
  margin-bottom: 14px;
  padding: 18px 20px;
  border-radius: 16px;
  border: 1px solid rgba(37, 93, 147, 0.15);
  background: rgba(255, 255, 255, 0.72);
}

.card-title {
  font-size: 16px;
  font-weight: 600;
}

.card-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.reservation-form {
  max-width: 660px;
}

.login-alert {
  margin-bottom: 18px;
}
</style>
