<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <el-space direction="vertical" fill :size="16" style="width: 100%">
      <el-card v-loading="detailLoading" shadow="never">
        <template #header>
          <div class="card-title">Meeting Room Detail</div>
        </template>
        <el-descriptions v-if="room" :column="2" border>
          <el-descriptions-item label="ID">{{ room.id }}</el-descriptions-item>
          <el-descriptions-item label="Name">{{ room.name }}</el-descriptions-item>
          <el-descriptions-item label="Capacity">{{ room.capacity }}</el-descriptions-item>
          <el-descriptions-item label="Location">{{ room.location }}</el-descriptions-item>
          <el-descriptions-item label="Status">
            <el-tag :type="room.status === 'AVAILABLE' ? 'success' : 'info'">
              {{ room.status }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="card-title">Available Time Slots</div>
        </template>

        <el-form :inline="true">
          <el-form-item label="Start Time">
            <el-date-picker
              v-model="startTime"
              type="datetime"
              placeholder="Select start time"
              value-format="YYYY-MM-DDTHH:mm:ss"
            />
          </el-form-item>
          <el-form-item label="End Time">
            <el-date-picker
              v-model="endTime"
              type="datetime"
              placeholder="Select end time"
              value-format="YYYY-MM-DDTHH:mm:ss"
            />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" :loading="slotLoading" @click="loadSlots">Search Slots</el-button>
          </el-form-item>
        </el-form>

        <el-table v-loading="slotLoading" :data="slots" border>
          <el-table-column prop="id" label="Slot ID" width="100" />
          <el-table-column prop="startTime" label="Start Time" min-width="220" />
          <el-table-column prop="endTime" label="End Time" min-width="220" />
          <el-table-column prop="status" label="Status" width="120" />
          <el-table-column label="Actions" width="120">
            <template #default="{ row }">
              <el-button link type="primary" @click="goReserve(row.id)">
                Reserve
              </el-button>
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
    ElMessage.error('Failed to load room detail')
  } finally {
    detailLoading.value = false
  }
}

const loadSlots = async () => {
  if (startTime.value && endTime.value && endTime.value <= startTime.value) {
    ElMessage.warning('End time must be later than start time')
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
    ElMessage.error('Failed to load available slots')
  } finally {
    slotLoading.value = false
  }
}

const goReserve = (timeSlotId) => {
  router.push({ path: '/reservation', query: { roomId, timeSlotId } })
}

onMounted(async () => {
  await loadDetail()
  await loadSlots()
})
</script>

<style scoped>
.card-title {
  font-size: 16px;
  font-weight: 600;
}
</style>
