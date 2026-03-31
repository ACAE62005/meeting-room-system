<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="page-hero compact-hero">
      <div class="hero-eyebrow">Smart Recommendation</div>
      <h1 class="section-heading">会议室检索与智能推荐</h1>
      <p class="section-subheading">
        输入参会人数、开始时间、预约时长和设备需求后，系统会寻找可连续预约的会议室，
        当前仅支持查询今天起未来 3 天内的空闲情况。
      </p>
    </section>

    <el-card shadow="never">
      <template #header>
        <div>
          <h2 class="section-heading section-title">推荐条件</h2>
          <p class="card-subtitle">把需要的信息填完整，推荐结果会更准确。</p>
        </div>
      </template>

      <el-form label-position="top" class="filter-form">
        <div class="filter-grid">
          <el-form-item label="关键词">
            <el-input v-model="filters.keyword" placeholder="如：会议室、行政楼、图书馆" clearable />
          </el-form-item>

          <el-form-item label="参会人数">
            <el-input-number v-model="filters.capacity" :min="1" :max="100" controls-position="right" />
          </el-form-item>

          <el-form-item label="设备需求">
            <el-select
              v-model="filters.requiredEquipment"
              multiple
              collapse-tags
              collapse-tags-tooltip
              placeholder="可多选"
            >
              <el-option
                v-for="item in equipmentOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="开始日期">
            <el-date-picker
              v-model="filters.startDate"
              type="date"
              placeholder="请选择日期"
              value-format="YYYY-MM-DD"
              :disabled-date="disabledBookingDate"
            />
          </el-form-item>

          <el-form-item label="开始时间">
            <el-time-select
              v-model="filters.startClock"
              placeholder="请选择时间"
              start="08:00"
              step="00:30"
              end="17:30"
              :min-time="minSelectableTime"
            />
          </el-form-item>

          <el-form-item label="预约时长">
            <el-select v-model="filters.durationMinutes">
              <el-option
                v-for="item in durationOptions"
                :key="item.value"
                :label="item.label"
                :value="item.value"
              />
            </el-select>
          </el-form-item>
        </div>

        <div class="filter-actions">
          <el-button type="primary" :loading="recommendLoading" @click="loadRecommendations">生成推荐</el-button>
          <el-button :loading="loading" @click="loadRooms">刷新清单</el-button>
          <el-button @click="resetAll">重置</el-button>
        </div>
      </el-form>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="toolbar-line toolbar-line--wrap">
          <div>
            <h2 class="section-heading section-title">智能推荐结果</h2>
            <p class="card-subtitle">推荐结果会优先展示更适合当前需求的房间。</p>
          </div>
          <div class="info-chip"><strong>结果数</strong> {{ recommendations.length }}</div>
        </div>
      </template>

      <el-empty
        v-if="showRecommendationEmpty"
        description="当前条件下暂无推荐结果，请调整参会人数、时间或设备需求。"
      />

      <div v-else class="recommend-grid">
        <article v-for="item in recommendations" :key="item.roomId" class="recommend-item">
          <div class="recommend-head">
            <div>
              <div class="recommend-title">{{ item.roomName }}</div>
              <div class="recommend-meta">{{ item.location }} · 可容纳 {{ item.capacity }} 人</div>
            </div>
            <el-tag type="danger" effect="dark">总分 {{ item.totalScore }}</el-tag>
          </div>

          <div class="score-grid">
            <div class="score-box">
              <span>容量</span>
              <strong>{{ item.capacityScore }}</strong>
            </div>
            <div class="score-box">
              <span>时间</span>
              <strong>{{ item.timeScore }}</strong>
            </div>
            <div class="score-box">
              <span>设备</span>
              <strong>{{ item.equipmentScore }}</strong>
            </div>
          </div>

          <p class="recommend-reason">{{ item.recommendationReason }}</p>
          <p class="recommend-time">{{ formatRecommendedTime(item) }}</p>

          <div class="recommend-actions">
            <el-button type="primary" plain @click="goDetail(item.roomId)">查看详情</el-button>
            <el-button type="primary" @click="goReserve(item)">按推荐预约</el-button>
          </div>
        </article>
      </div>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="toolbar-line toolbar-line--wrap">
          <div>
            <h2 class="section-heading section-title">会议室清单</h2>
            <p class="card-subtitle">这里展示全部基础会议室数据，方便你做全量浏览。</p>
          </div>
          <div class="chip-list">
            <div class="info-chip"><strong>总数</strong> {{ rooms.length }}</div>
            <div class="info-chip"><strong>可用</strong> {{ availableCount }}</div>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" :data="rooms" border>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="名称" min-width="180" />
        <el-table-column prop="capacity" label="容量" width="100" />
        <el-table-column prop="location" label="位置" min-width="220" />
        <el-table-column label="状态" width="130">
          <template #default="{ row }">
            <el-tag :type="row.status === 'AVAILABLE' ? 'success' : 'info'">
              {{ row.status === 'AVAILABLE' ? '可用' : row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180">
          <template #default="{ row }">
            <div class="table-actions">
              <el-button link type="primary" @click="goDetail(row.id)">详情</el-button>
              <el-button link @click="goReserve(row.id)">预约</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </page-container>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
import { getRecommendedRooms, getRoomList } from '../api/room'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'

const router = useRouter()
const loading = ref(false)
const recommendLoading = ref(false)
const hasRecommendationSearched = ref(false)
const rooms = ref([])
const recommendations = ref([])

const filters = reactive({
  keyword: '',
  capacity: 10,
  requiredEquipment: [],
  startDate: '',
  startClock: '',
  durationMinutes: 30
})

const equipmentOptions = [
  { label: '投影仪', value: '投影仪' },
  { label: '白板', value: '白板' },
  { label: '视频会议', value: '视频会议' },
  { label: '电视大屏', value: '电视大屏' },
  { label: '显示器', value: '显示器' },
  { label: '麦克风', value: '麦克风' },
  { label: '会议电话', value: '会议电话' }
]

const durationOptions = [
  { label: '30 分钟', value: 30 },
  { label: '1 小时', value: 60 },
  { label: '1 小时 30 分钟', value: 90 },
  { label: '2 小时', value: 120 },
  { label: '2 小时 30 分钟', value: 150 },
  { label: '3 小时', value: 180 }
]

const availableCount = computed(() => rooms.value.filter((room) => room.status === 'AVAILABLE').length)
const showRecommendationEmpty = computed(() => hasRecommendationSearched.value && !recommendations.value.length)

const pad = (value) => String(value).padStart(2, '0')

const formatDateTimeString = (date) => {
  const year = date.getFullYear()
  const month = pad(date.getMonth() + 1)
  const day = pad(date.getDate())
  const hour = pad(date.getHours())
  const minute = pad(date.getMinutes())
  const second = pad(date.getSeconds())
  return `${year}-${month}-${day}T${hour}:${minute}:${second}`
}

const disabledBookingDate = (date) => {
  const todayStart = new Date()
  todayStart.setHours(0, 0, 0, 0)

  const latestDate = new Date()
  latestDate.setHours(23, 59, 59, 999)
  latestDate.setDate(latestDate.getDate() + 3)

  return date.getTime() < todayStart.getTime() || date.getTime() > latestDate.getTime()
}

const buildStartDateTime = () => {
  if (!filters.startDate || !filters.startClock) {
    return ''
  }

  return `${filters.startDate}T${filters.startClock}:00`
}

const addMinutes = (dateTimeString, minutes) => {
  const date = new Date(dateTimeString)
  date.setMinutes(date.getMinutes() + minutes)
  return formatDateTimeString(date)
}

const isPastStartTime = (dateTimeString = buildStartDateTime()) => {
  if (!dateTimeString) {
    return false
  }

  return new Date(dateTimeString).getTime() < Date.now()
}

const getCurrentTimeString = () => {
  const now = new Date()
  return `${pad(now.getHours())}:${pad(now.getMinutes())}`
}

const minSelectableTime = computed(() => {
  if (!filters.startDate) {
    return '08:00'
  }

  const today = new Date()
  const todayString = `${today.getFullYear()}-${pad(today.getMonth() + 1)}-${pad(today.getDate())}`
  if (filters.startDate !== todayString) {
    return '08:00'
  }

  const currentTime = getCurrentTimeString()
  if (currentTime > '17:30') {
    return '23:30'
  }
  if (currentTime < '08:00') {
    return '08:00'
  }

  return currentTime
})

const loadRooms = async () => {
  loading.value = true
  try {
    const res = await getRoomList({ requiredCapacity: filters.capacity || undefined })
    rooms.value = res.data || []
  } catch (error) {
    ElMessage.error('会议室列表加载失败')
  } finally {
    loading.value = false
  }
}

const buildRecommendationPayload = () => {
  const startTime = buildStartDateTime()
  return {
    keyword: filters.keyword || undefined,
    capacity: filters.capacity || undefined,
    startTime: startTime || undefined,
    endTime: startTime ? addMinutes(startTime, filters.durationMinutes) : undefined,
    requiredEquipment: filters.requiredEquipment?.length ? filters.requiredEquipment : undefined
  }
}

const loadRecommendations = async () => {
  const startTime = buildStartDateTime()
  if (isPastStartTime(startTime)) {
    ElMessage.warning('开始时间不能早于当前时间')
    return
  }

  recommendLoading.value = true
  hasRecommendationSearched.value = true
  try {
    const res = await getRecommendedRooms(buildRecommendationPayload())
    recommendations.value = res.data || []
    if (!recommendations.value.length) {
      ElMessage.warning('没有找到满足当前条件的推荐会议室')
    }
  } catch (error) {
    ElMessage.error('智能推荐加载失败')
  } finally {
    recommendLoading.value = false
  }
}

const resetAll = () => {
  filters.keyword = ''
  filters.capacity = 10
  filters.requiredEquipment = []
  filters.startDate = ''
  filters.startClock = ''
  filters.durationMinutes = 30
  recommendations.value = []
  hasRecommendationSearched.value = false
  loadRooms()
}

const goDetail = (id) => {
  router.push(`/rooms/${id}`)
}

const calculateDurationMinutes = (startTime, endTime) => {
  if (!startTime || !endTime) {
    return undefined
  }

  const durationMinutes = Math.round((new Date(endTime).getTime() - new Date(startTime).getTime()) / 60000)
  return durationMinutes > 0 ? durationMinutes : undefined
}

const goReserve = (target, timeSlotId) => {
  if (typeof target === 'object' && target !== null && 'roomId' in target) {
    const query = { roomId: target.roomId }
    const durationMinutes = calculateDurationMinutes(target.recommendedStartTime, target.recommendedEndTime)

    if (target.recommendedTimeSlotId) {
      query.timeSlotId = target.recommendedTimeSlotId
    }
    if (target.recommendedStartTime) {
      query.startTime = target.recommendedStartTime
    }
    if (target.recommendedEndTime) {
      query.endTime = target.recommendedEndTime
    }
    if (durationMinutes) {
      query.durationMinutes = durationMinutes
    }

    router.push({ path: '/reservation', query })
    return
  }

  const query = { roomId: target }
  if (timeSlotId) {
    query.timeSlotId = timeSlotId
  }

  const startTime = buildStartDateTime()
  if (startTime && !isPastStartTime(startTime)) {
    query.startTime = startTime
    query.durationMinutes = filters.durationMinutes
    query.endTime = addMinutes(startTime, filters.durationMinutes)
  }

  router.push({ path: '/reservation', query })
}

const formatRecommendedTime = (item) => {
  if (!item.recommendedStartTime || !item.recommendedEndTime) {
    return '暂无可推荐时段'
  }

  return `${item.recommendedStartTime.replace('T', ' ')} 至 ${item.recommendedEndTime.replace('T', ' ')}`
}

onMounted(loadRooms)
</script>

<style scoped>
.compact-hero {
  padding-top: 28px;
  padding-bottom: 28px;
}

.section-title {
  font-size: clamp(1.35rem, 1.1rem + 0.5vw, 1.8rem);
}

.filter-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 8px 16px;
}

.filter-actions,
.recommend-actions,
.table-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.recommend-grid {
  display: grid;
  gap: 16px;
}

.recommend-item {
  padding: 20px;
  border-radius: 20px;
  border: 1px solid rgba(24, 81, 137, 0.08);
  background: rgba(248, 251, 255, 0.9);
}

.recommend-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.recommend-title {
  font-size: 1.12rem;
  font-weight: 800;
}

.recommend-meta,
.recommend-reason,
.recommend-time {
  color: var(--text-sub);
  line-height: 1.8;
}

.recommend-meta {
  margin-top: 6px;
}

.recommend-reason,
.recommend-time {
  margin: 0 0 12px;
}

.score-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
  margin-bottom: 16px;
}

.score-box {
  padding: 12px;
  border-radius: 16px;
  background: rgba(241, 246, 252, 0.92);
  text-align: center;
}

.score-box span {
  display: block;
  margin-bottom: 6px;
  color: var(--text-sub);
  font-size: 0.84rem;
}

.score-box strong {
  font-size: 1.5rem;
  color: var(--text-main);
}

@media (max-width: 1024px) {
  .filter-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 768px) {
  .filter-grid,
  .score-grid {
    grid-template-columns: 1fr;
  }

  .recommend-head {
    flex-direction: column;
  }
}
</style>
