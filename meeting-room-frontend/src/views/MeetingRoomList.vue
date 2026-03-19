<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <section class="intro-card">
      <h2 class="section-heading">会议室检索与智能推荐</h2>
      <p class="section-subheading">
        输入参会人数、目标时间和设备需求后，系统会给出排序靠前的候选会议室，并展示推荐理由与评分明细。
      </p>
    </section>

    <el-card shadow="never" class="filter-card">
      <template #header>
        <div class="table-head">
          <span>推荐条件</span>
          <el-tag type="warning">推荐维度：容量 + 时间 + 设备</el-tag>
        </div>
      </template>

      <el-form label-width="92px" class="filter-form">
        <el-row :gutter="16">
          <el-col :xs="24" :md="8">
            <el-form-item label="关键词">
              <el-input v-model="filters.keyword" placeholder="如：会议室、行政楼、图书馆" clearable />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="参会人数">
              <el-input-number v-model="filters.capacity" :min="1" :max="100" controls-position="right" />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="设备需求">
              <el-select
                v-model="filters.requiredEquipment"
                multiple
                collapse-tags
                collapse-tags-tooltip
                placeholder="可多选"
                style="width: 100%"
              >
                <el-option
                  v-for="item in equipmentOptions"
                  :key="item.value"
                  :label="item.label"
                  :value="item.value"
                />
              </el-select>
            </el-form-item>
          </el-col>
        </el-row>

        <el-row :gutter="16">
          <el-col :xs="24" :md="16">
            <el-form-item label="预约时间">
              <el-date-picker
                v-model="filters.timeRange"
                type="datetimerange"
                range-separator="至"
                start-placeholder="开始时间"
                end-placeholder="结束时间"
                value-format="YYYY-MM-DDTHH:mm:ss"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :xs="24" :md="8">
            <el-form-item label="操作">
              <el-space wrap>
                <el-button type="primary" :loading="recommendLoading" @click="loadRecommendations">生成推荐</el-button>
                <el-button :loading="loading" @click="loadRooms">刷新清单</el-button>
                <el-button @click="resetAll">重置</el-button>
              </el-space>
            </el-form-item>
          </el-col>
        </el-row>
      </el-form>
    </el-card>

    <el-card shadow="never" class="recommend-card">
      <template #header>
        <div class="table-head">
          <span>智能推荐结果</span>
          <el-space>
            <el-tag type="success">结果数 {{ recommendations.length }}</el-tag>
            <el-tag type="info">三因素综合评分</el-tag>
          </el-space>
        </div>
      </template>

      <el-empty
        v-if="showRecommendationEmpty"
        description="当前条件下暂无推荐结果，请调整参会人数、时间或设备需求。"
      />

      <div v-else class="recommend-grid">
        <el-card
          v-for="item in recommendations"
          :key="item.roomId"
          shadow="hover"
          class="recommend-item"
        >
          <div class="recommend-head">
            <div>
              <div class="recommend-title">{{ item.roomName }}</div>
              <div class="recommend-meta">{{ item.location }} · 可容纳 {{ item.capacity }} 人</div>
            </div>
            <el-tag type="danger" effect="dark">总分 {{ item.totalScore }}</el-tag>
          </div>

          <div class="score-grid">
            <div class="score-box">
              <span>容量匹配</span>
              <strong>{{ item.capacityScore }}</strong>
            </div>
            <div class="score-box">
              <span>时间匹配</span>
              <strong>{{ item.timeScore }}</strong>
            </div>
            <div class="score-box">
              <span>设备匹配</span>
              <strong>{{ item.equipmentScore }}</strong>
            </div>
          </div>

          <div class="recommend-section">
            <div class="recommend-label">推荐理由</div>
            <p class="recommend-reason">{{ item.recommendationReason }}</p>
          </div>

          <div class="recommend-section">
            <div class="recommend-label">推荐时段</div>
            <p class="recommend-time">
              {{ formatRecommendedTime(item) }}
            </p>
          </div>

          <div class="recommend-section">
            <div class="recommend-label">设备情况</div>
            <el-space wrap>
              <el-tag
                v-for="equipment in item.roomEquipment"
                :key="`${item.roomId}-${equipment}`"
                :type="item.matchedEquipment?.includes(equipment) ? 'success' : 'info'"
              >
                {{ equipment }}
              </el-tag>
              <el-tag v-if="!item.roomEquipment?.length" type="info">暂无设备数据</el-tag>
            </el-space>
          </div>

          <div class="recommend-actions">
            <el-button link type="primary" @click="goDetail(item.roomId)">查看详情</el-button>
            <el-button link @click="goReserve(item.roomId, item.recommendedTimeSlotId)">按推荐预约</el-button>
          </div>
        </el-card>
      </div>
    </el-card>

    <el-card shadow="never" class="table-card">
      <template #header>
        <div class="table-head">
          <span>基础会议室清单</span>
          <el-space>
            <el-tag type="info">总数 {{ rooms.length }}</el-tag>
            <el-tag type="success">可用 {{ availableCount }}</el-tag>
            <el-tag type="warning">最小容量 {{ filters.capacity || 1 }}</el-tag>
          </el-space>
        </div>
      </template>

      <el-form :inline="true" class="quick-form">
        <el-form-item label="快速筛选">
          <span class="quick-text">列表按最小容量展示，推荐结果以评分排序。</span>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="rooms" border style="width: 100%">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="名称" min-width="200" />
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
            <el-space>
              <el-button link type="primary" @click="goDetail(row.id)">详情</el-button>
              <el-button link @click="goReserve(row.id)">预约</el-button>
            </el-space>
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
  timeRange: []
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

const availableCount = computed(() => rooms.value.filter((room) => room.status === 'AVAILABLE').length)
const showRecommendationEmpty = computed(() => hasRecommendationSearched.value && !recommendations.value.length)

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

const buildRecommendationPayload = () => ({
  keyword: filters.keyword || undefined,
  capacity: filters.capacity || undefined,
  startTime: filters.timeRange?.[0] || undefined,
  endTime: filters.timeRange?.[1] || undefined,
  requiredEquipment: filters.requiredEquipment?.length ? filters.requiredEquipment : undefined
})

const loadRecommendations = async () => {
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
  filters.timeRange = []
  recommendations.value = []
  hasRecommendationSearched.value = false
  loadRooms()
}

const goDetail = (id) => {
  router.push(`/rooms/${id}`)
}

const goReserve = (roomId, timeSlotId) => {
  const query = { roomId }
  if (timeSlotId) {
    query.timeSlotId = timeSlotId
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
.intro-card {
  margin-bottom: 14px;
  padding: 18px 20px;
  border-radius: 16px;
  border: 1px solid rgba(37, 93, 147, 0.15);
  background: rgba(255, 255, 255, 0.72);
}

.filter-card {
  margin-bottom: 14px;
}

.recommend-card {
  margin-bottom: 14px;
}

.filter-form,
.quick-form {
  margin-bottom: -18px;
}

.table-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  font-size: 16px;
  font-weight: 600;
}

.recommend-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(280px, 1fr));
  gap: 14px;
}

.recommend-item {
  border-radius: 18px;
}

.recommend-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.recommend-title {
  font-size: 18px;
  font-weight: 700;
  color: #223046;
}

.recommend-meta {
  margin-top: 6px;
  color: #6a7e92;
  font-size: 13px;
}

.score-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 10px;
  margin-bottom: 16px;
}

.score-box {
  padding: 12px 10px;
  border-radius: 14px;
  background: rgba(242, 247, 252, 0.95);
  text-align: center;
}

.score-box span {
  display: block;
  margin-bottom: 6px;
  color: #72859b;
  font-size: 12px;
}

.score-box strong {
  font-size: 22px;
  color: #24588d;
}

.recommend-section {
  margin-bottom: 14px;
}

.recommend-label {
  margin-bottom: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #5a6d82;
}

.recommend-reason,
.recommend-time,
.quick-text {
  margin: 0;
  color: #5d6f83;
  line-height: 1.7;
}

.recommend-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

@media (max-width: 768px) {
  .table-head {
    align-items: flex-start;
    flex-direction: column;
  }

  .score-grid {
    grid-template-columns: 1fr;
  }
}
</style>
