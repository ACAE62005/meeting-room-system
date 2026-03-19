<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="detail-intro">
      <h2 class="section-heading">会议室详情</h2>
      <p class="section-subheading">
        {{ room?.name ? `当前查看：${room.name}` : '查看会议室信息与可预约时间段' }}
      </p>
    </section>

    <el-space direction="vertical" fill :size="14" style="width: 100%">
      <el-card v-loading="detailLoading" shadow="never">
        <template #header>
          <div class="card-title">基本信息</div>
        </template>

        <el-descriptions v-if="room" :column="2" border>
          <el-descriptions-item label="ID">{{ room.id }}</el-descriptions-item>
          <el-descriptions-item label="名称">{{ room.name }}</el-descriptions-item>
          <el-descriptions-item label="容量">{{ room.capacity }}</el-descriptions-item>
          <el-descriptions-item label="位置">{{ room.location }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="room.status === 'AVAILABLE' ? 'success' : 'info'">
              {{ room.status === 'AVAILABLE' ? '可用' : room.status === 'UNAVAILABLE' ? '不可用' : '维护中' }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="card-title">可用时间段</div>
        </template>

        <el-form :inline="true" class="slot-filter">
          <el-form-item label="开始时间">
            <el-date-picker
              v-model="startTime"
              type="datetime"
              placeholder="选择开始时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
            />
          </el-form-item>
          <el-form-item label="结束时间">
            <el-date-picker
              v-model="endTime"
              type="datetime"
              placeholder="选择结束时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
            />
          </el-form-item>
          <el-form-item>
            <el-space>
              <el-button type="primary" :loading="slotLoading" @click="loadSlots">搜索时段</el-button>
              <el-button @click="goReserve()">去预约页</el-button>
            </el-space>
          </el-form-item>
        </el-form>

        <el-table v-loading="slotLoading" :data="slots" border>
          <el-table-column prop="id" label="时段ID" width="100" />
          <el-table-column prop="startTime" label="开始时间" min-width="220" />
          <el-table-column prop="endTime" label="结束时间" min-width="220" />
          <el-table-column prop="status" label="状态" width="120" />
          <el-table-column label="操作" width="120">
            <template #default="{ row }">
              <el-button link type="primary" @click="goReserve(row.id)">预约</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-space>
  </page-container>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import { getRoomDetail, getTimeSlots } from '../api/room'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'

const route = useRoute()
const router = useRouter()
const roomId = Number(route.params.id)

const room = ref(null)
const detailLoading = ref(false)
const slotLoading = ref(false)
const slots = ref([])
const startTime = ref('')
const endTime = ref('')

const loadDetail = async () => {
  detailLoading.value = true
  try {
    const res = await getRoomDetail(roomId)
    room.value = res.data || null
  } catch (error) {
    ElMessage.error('会议室详情加载失败')
  } finally {
    detailLoading.value = false
  }
}

const loadSlots = async () => {
  if (startTime.value && endTime.value && endTime.value <= startTime.value) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }

  slotLoading.value = true
  try {
    const params = {}
    if (startTime.value) params.startTime = startTime.value
    if (endTime.value) params.endTime = endTime.value
    const res = await getTimeSlots(roomId, params)
    slots.value = res.data || []
  } catch (error) {
    ElMessage.error('可用时段加载失败')
  } finally {
    slotLoading.value = false
  }
}

const goReserve = (timeSlotId) => {
  const query = { roomId }
  if (timeSlotId) query.timeSlotId = timeSlotId
  router.push({ path: '/reservation', query })
}

onMounted(async () => {
  await loadDetail()
  await loadSlots()
})
</script>

<style scoped>
.detail-intro {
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

.slot-filter {
  margin-bottom: -16px;
}
</style>
