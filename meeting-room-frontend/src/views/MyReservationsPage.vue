<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="page-hero compact-hero">
      <div class="hero-eyebrow">My Reservations</div>
      <h1 class="section-heading">我的预约</h1>
      <p class="section-subheading">
        这里集中查看个人预约记录，并支持取消预约或删除已取消的记录。
      </p>
    </section>

    <el-card shadow="never">
      <template #header>
        <div class="toolbar-line toolbar-line--wrap">
          <div>
            <h2 class="section-heading section-title">预约记录</h2>
            <p class="card-subtitle">按当前登录账号展示个人预约状态。</p>
          </div>
          <el-button
            v-if="currentUser"
            type="primary"
            plain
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
            <el-tag :type="statusTagType(row)">
              {{ statusText(row) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="创建时间" min-width="180" />
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button
                link
                type="danger"
                :disabled="!row.cancellable"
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
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </page-container>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { cancelReservation, deleteReservationRecord, getMyReservations } from '../api/reservation'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'
import { useAppStore } from '../store'

const appStore = useAppStore()

if (!appStore.user && localStorage.getItem('user')) {
  appStore.initializeFromStorage()
}

const myReservations = ref([])
const recordLoading = ref(false)
const currentUser = computed(() => appStore.user)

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

const formatRange = (startTime, endTime) => {
  if (!startTime || !endTime) {
    return '-'
  }
  return `${String(startTime).replace('T', ' ')} 至 ${String(endTime).replace('T', ' ')}`
}

const statusTagType = (row) => {
  if (row?.status === 'CANCELLED') return 'info'
  if (row?.expired) return 'info'
  if (row?.status === 'CONFIRMED') return 'success'
  if (row?.status === 'PENDING') return 'warning'
  return 'info'
}

const statusText = (row) => {
  if (row?.status === 'CANCELLED') return '已取消'
  if (row?.expired) return '已结束'
  if (row?.status === 'CONFIRMED') return '已确认'
  if (row?.status === 'PENDING') return '待处理'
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

watch(
  () => currentUser.value?.id,
  async () => {
    await loadMyReservations()
  },
  { immediate: true }
)
</script>

<style scoped>
.compact-hero {
  padding-top: 28px;
  padding-bottom: 28px;
}

.section-title {
  font-size: clamp(1.35rem, 1.1rem + 0.5vw, 1.8rem);
}

.table-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}
</style>
