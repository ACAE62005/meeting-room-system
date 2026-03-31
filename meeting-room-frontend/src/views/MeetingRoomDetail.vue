<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="page-hero">
      <div class="toolbar-line toolbar-line--wrap">
        <div>
          <div class="hero-eyebrow">Room Detail</div>
          <h1 class="section-heading">会议室详情</h1>
          <p class="section-subheading">
            {{ room?.name ? `当前查看：${room.name}` : '查看会议室信息与可预约时间段' }}，
            当前仅展示今天起未来 3 天内的空闲时段。
          </p>
        </div>

        <div class="metric-grid hero-metrics">
          <article class="metric-card">
            <span class="metric-label">会议室名称</span>
            <strong class="metric-value">{{ room?.name || '加载中' }}</strong>
            <span class="metric-note">位置与容量信息在下方同步展示</span>
          </article>
          <article class="metric-card">
            <span class="metric-label">可选时段</span>
            <strong class="metric-value">{{ slots.length }}</strong>
            <span class="metric-note">按当前筛选条件动态更新</span>
          </article>
          <article class="metric-card">
            <span class="metric-label">当前状态</span>
            <strong class="metric-value">{{ statusText(room?.status) }}</strong>
            <span class="metric-note">可用状态的会议室可直接进入预约流程</span>
          </article>
        </div>
      </div>
    </section>

    <section class="surface-grid surface-grid--split">
      <el-card v-loading="detailLoading" shadow="never">
        <template #header>
          <div>
            <h2 class="section-heading section-title">基本信息</h2>
            <p class="card-subtitle">聚焦展示会议室状态、位置和容量，方便快速判断是否值得预约。</p>
          </div>
        </template>

        <el-descriptions v-if="room" :column="2" border class="detail-table">
          <el-descriptions-item label="ID">{{ room.id }}</el-descriptions-item>
          <el-descriptions-item label="名称">{{ room.name }}</el-descriptions-item>
          <el-descriptions-item label="容量">{{ room.capacity }}</el-descriptions-item>
          <el-descriptions-item label="位置">{{ room.location }}</el-descriptions-item>
          <el-descriptions-item label="状态">
            <el-tag :type="room.status === 'AVAILABLE' ? 'success' : 'info'">
              {{ statusText(room.status) }}
            </el-tag>
          </el-descriptions-item>
        </el-descriptions>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div>
            <h2 class="section-heading section-title">预约操作</h2>
            <p class="card-subtitle">可按时间范围查看空闲时段，也可直接跳转到预约页继续完成操作。</p>
          </div>
        </template>

        <div class="action-list">
          <article class="action-item">
            <h3>先看空闲，再做决定</h3>
            <p>你可以先输入开始和结束时间查看更小范围的可用区间，再决定是否预约。</p>
          </article>
          <article class="action-item">
            <h3>一键进入预约</h3>
            <p>如果已经确认房间，可直接跳转预约页并自动带入会议室信息。</p>
          </article>
          <div class="form-actions">
            <el-button type="primary" @click="goReserve()">前往预约页</el-button>
          </div>
        </div>
      </el-card>
    </section>

    <el-card shadow="never">
      <template #header>
        <div class="toolbar-line toolbar-line--wrap">
          <div>
            <h2 class="section-heading section-title">可用时间段</h2>
            <p class="card-subtitle">按时间范围检索会议室空闲时段，便于进一步确认预约方案。</p>
          </div>
          <div class="info-chip"><strong>结果数</strong> {{ slots.length }}</div>
        </div>
      </template>

      <el-form label-position="top" class="slot-filter">
        <div class="slot-filter__grid">
          <el-form-item label="开始时间">
            <el-date-picker
              v-model="startTime"
              type="datetime"
              placeholder="选择开始时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
              :disabled-date="disabledBookingDate"
            />
          </el-form-item>
          <el-form-item label="结束时间">
            <el-date-picker
              v-model="endTime"
              type="datetime"
              placeholder="选择结束时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
              :disabled-date="disabledBookingDate"
            />
          </el-form-item>
        </div>

        <div class="form-actions">
          <el-button type="primary" :loading="slotLoading" @click="loadSlots">搜索时段</el-button>
          <el-button @click="goReserve()">去预约页</el-button>
        </div>
      </el-form>

      <el-table v-loading="slotLoading" :data="slots" border style="margin-top: 18px">
        <el-table-column prop="id" label="时段 ID" width="100" />
        <el-table-column prop="startTime" label="开始时间" min-width="220" />
        <el-table-column prop="endTime" label="结束时间" min-width="220" />
        <el-table-column prop="status" label="状态" width="120" />
        <el-table-column label="操作" width="140">
          <template #default="{ row }">
            <el-button link type="primary" @click="goReserve(row.id)">预约</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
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

const disabledBookingDate = (date) => {
  const todayStart = new Date()
  todayStart.setHours(0, 0, 0, 0)

  const latestDate = new Date()
  latestDate.setHours(23, 59, 59, 999)
  latestDate.setDate(latestDate.getDate() + 3)

  return date.getTime() < todayStart.getTime() || date.getTime() > latestDate.getTime()
}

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

const statusText = (status) => {
  if (status === 'AVAILABLE') return '可用'
  if (status === 'UNAVAILABLE') return '不可用'
  if (status === 'MAINTENANCE') return '维护中'
  return '未知'
}

onMounted(async () => {
  await loadDetail()
  await loadSlots()
})
</script>

<style scoped>
.hero-metrics {
  width: min(520px, 100%);
}

.section-title {
  font-size: clamp(1.35rem, 1.1rem + 0.5vw, 1.9rem);
}

.detail-table {
  --el-descriptions-table-border: rgba(30, 80, 132, 0.09);
}

.action-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.action-item {
  padding: 18px;
  border-radius: 20px;
  background: rgba(246, 250, 255, 0.86);
  border: 1px solid rgba(24, 81, 137, 0.08);
}

.action-item h3 {
  margin: 0 0 8px;
  font-size: 1rem;
}

.action-item p {
  margin: 0;
  color: var(--text-sub);
  line-height: 1.75;
}

.slot-filter {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.slot-filter__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 16px;
}

.form-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

@media (max-width: 768px) {
  .slot-filter__grid {
    grid-template-columns: 1fr;
  }

  .form-actions {
    flex-direction: column;
  }
}
</style>
