<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <el-card shadow="never">
      <template #header>
        <div class="card-title">Meeting Rooms</div>
      </template>

      <el-form :inline="true">
        <el-form-item label="Min Capacity">
          <el-input-number v-model="requiredCapacity" :min="1" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="loadRooms">Search</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="rooms" border style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="Name" min-width="220" />
        <el-table-column prop="capacity" label="Capacity" width="100" />
        <el-table-column prop="location" label="Location" min-width="220" />
        <el-table-column label="Status" width="130">
          <template #default="{ row }">
            <el-tag :type="row.status === 'AVAILABLE' ? 'success' : 'info'">
              {{ row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="Actions" width="180">
          <template #default="{ row }">
            <el-space>
              <el-button link type="primary" @click="goDetail(row.id)">Detail</el-button>
              <el-button link @click="goReserve(row.id)">Reserve</el-button>
            </el-space>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </page-container>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { getRoomList } from '../api/room'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'

const router = useRouter()
const loading = ref(false)
const requiredCapacity = ref(10)
const rooms = ref([])

const loadRooms = async () => {
  loading.value = true
  try {
    const res = await getRoomList({ requiredCapacity: requiredCapacity.value })
    rooms.value = res.data || []
  } catch (error) {
    ElMessage.error('Failed to load meeting rooms')
  } finally {
    loading.value = false
  }
}

const goDetail = (id) => {
  router.push(`/rooms/${id}`)
}

const goReserve = (roomId) => {
  router.push({ path: '/reservation', query: { roomId } })
}

onMounted(loadRooms)
</script>

<style scoped>
.card-title {
  font-size: 16px;
  font-weight: 600;
}
</style>
