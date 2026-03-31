<template>
  <div class="section-shell">
    <el-card shadow="never">
      <template #header>
        <div class="toolbar-line toolbar-line--wrap">
          <div>
            <h2 class="section-heading section-title">会议室管理</h2>
            <p class="card-subtitle">集中维护会议室基础信息与状态，确保推荐和预约结果可信。</p>
          </div>
          <el-button type="primary" @click="openCreateDialog">新增会议室</el-button>
        </div>
      </template>

      <div class="metric-strip">
        <div class="info-chip"><strong>当前页</strong> {{ pagination.current }}</div>
        <div class="info-chip"><strong>每页数量</strong> {{ pagination.size }}</div>
        <div class="info-chip"><strong>总记录</strong> {{ pagination.total }}</div>
      </div>

      <el-form label-position="top" :model="query" class="query-grid">
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="会议室名称 / 位置" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable>
            <el-option label="可用" value="AVAILABLE" />
            <el-option label="不可用" value="UNAVAILABLE" />
            <el-option label="维护中" value="MAINTENANCE" />
          </el-select>
        </el-form-item>
      </el-form>

      <div class="toolbar-line toolbar-line--wrap query-actions">
        <div class="table-caption">支持按名称、位置和状态快速筛选会议室资源。</div>
        <div class="table-actions">
          <el-button type="primary" :loading="loading" @click="handleSearch">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </div>
      </div>

      <el-table v-loading="loading" :data="tableData" border style="margin-top: 16px">
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="capacity" label="容量" width="100" />
        <el-table-column prop="location" label="位置" min-width="220" show-overflow-tooltip />
        <el-table-column label="设备信息" min-width="190">
          <template #default="{ row }">
            <div class="equipment-cell">
              <div v-if="row.equipmentNames?.length" class="equipment-tags">
                <el-tag
                  v-for="item in getVisibleEquipment(row.equipmentNames)"
                  :key="`${row.id}-${item}`"
                  size="small"
                  effect="plain"
                >
                  {{ item }}
                </el-tag>
                <el-tooltip
                  v-if="getHiddenEquipmentCount(row.equipmentNames) > 0"
                  :content="row.equipmentNames.join('、')"
                  placement="top"
                >
                  <el-tag size="small" type="info" effect="plain">
                    +{{ getHiddenEquipmentCount(row.equipmentNames) }}
                  </el-tag>
                </el-tooltip>
              </div>
              <span v-else class="empty-text">未填写</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="140">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" fixed="right">
          <template #default="{ row }">
            <div class="row-actions">
              <el-button link type="primary" @click="openEditDialog(row)">编辑</el-button>
              <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
            </div>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager">
        <el-pagination
          background
          layout="total, sizes, prev, pager, next, jumper"
          :total="pagination.total"
          :current-page="pagination.current"
          :page-size="pagination.size"
          :page-sizes="[5, 10, 20, 50]"
          @current-change="handleCurrentChange"
          @size-change="handleSizeChange"
        />
      </div>
    </el-card>

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="600px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top" class="dialog-form">
        <div class="dialog-grid">
          <el-form-item label="名称" prop="name">
            <el-input v-model="form.name" placeholder="请输入会议室名称" />
          </el-form-item>
          <el-form-item label="容量" prop="capacity">
            <el-input-number v-model="form.capacity" :min="1" :max="1000" />
          </el-form-item>
        </div>

        <el-form-item label="位置" prop="location">
          <el-input v-model="form.location" placeholder="请输入会议室位置" />
        </el-form-item>

        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status">
            <el-option label="可用" value="AVAILABLE" />
            <el-option label="不可用" value="UNAVAILABLE" />
            <el-option label="维护中" value="MAINTENANCE" />
          </el-select>
        </el-form-item>

        <el-form-item label="设备信息">
          <el-select
            v-model="form.equipmentNames"
            multiple
            filterable
            allow-create
            default-first-option
            placeholder="可多选，也可直接输入设备名称后回车"
          >
            <el-option v-for="item in equipmentOptions" :key="item" :label="item" :value="item" />
          </el-select>
          <div class="field-tip">建议填写投影仪、白板、显示器、视频会议、麦克风等常用设备。</div>
        </el-form-item>
      </el-form>

      <template #footer>
        <div class="table-actions">
          <el-button @click="dialog.visible = false">取消</el-button>
          <el-button type="primary" :loading="dialog.submitting" @click="submitForm">确认</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  createAdminRoom,
  deleteAdminRoom,
  getAdminRoomPage,
  updateAdminRoom
} from '../api/admin'

const loading = ref(false)
const tableData = ref([])
const formRef = ref()

const query = reactive({
  keyword: '',
  status: ''
})

const pagination = reactive({
  current: 1,
  size: 10,
  total: 0
})

const dialog = reactive({
  visible: false,
  title: '新增会议室',
  editingId: null,
  submitting: false
})

const equipmentOptions = ['投影仪', '白板', '显示器', '视频会议', '麦克风', '会议电话', '电视大屏']

const form = reactive({
  name: '',
  capacity: 10,
  location: '',
  status: 'AVAILABLE',
  equipmentNames: []
})

const rules = {
  name: [{ required: true, message: '请输入会议室名称', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入会议室容量', trigger: 'change' }],
  location: [{ required: true, message: '请输入会议室位置', trigger: 'blur' }],
  status: [{ required: true, message: '请选择状态', trigger: 'change' }]
}

const normalizePage = (data) => {
  if (Array.isArray(data)) {
    return {
      list: data,
      total: data.length
    }
  }

  const list = data?.records || data?.items || data?.list || []
  const total = data?.total ?? list.length
  return { list, total }
}

const loadTable = async () => {
  loading.value = true
  try {
    const res = await getAdminRoomPage({
      current: pagination.current,
      size: pagination.size,
      keyword: query.keyword,
      status: query.status
    })

    if (res.code !== 200) {
      ElMessage.error(res.message || '会议室列表加载失败')
      return
    }

    const page = normalizePage(res.data)
    tableData.value = page.list
    pagination.total = page.total
  } finally {
    loading.value = false
  }
}

const handleSearch = () => {
  pagination.current = 1
  loadTable()
}

const resetQuery = () => {
  query.keyword = ''
  query.status = ''
  pagination.current = 1
  loadTable()
}

const handleCurrentChange = (current) => {
  pagination.current = current
  loadTable()
}

const handleSizeChange = (size) => {
  pagination.size = size
  pagination.current = 1
  loadTable()
}

const openCreateDialog = () => {
  dialog.title = '新增会议室'
  dialog.editingId = null
  dialog.visible = true
}

const openEditDialog = (row) => {
  dialog.title = '编辑会议室'
  dialog.editingId = row.id
  form.name = row.name
  form.capacity = row.capacity
  form.location = row.location
  form.status = row.status
  form.equipmentNames = [...(row.equipmentNames || [])]
  dialog.visible = true
}

const resetForm = () => {
  formRef.value?.resetFields()
  form.name = ''
  form.capacity = 10
  form.location = ''
  form.status = 'AVAILABLE'
  form.equipmentNames = []
  dialog.editingId = null
}

const submitForm = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  dialog.submitting = true
  try {
    const payload = {
      name: form.name,
      capacity: form.capacity,
      location: form.location,
      status: form.status,
      equipmentNames: form.equipmentNames
    }

    const res = dialog.editingId
      ? await updateAdminRoom(dialog.editingId, payload)
      : await createAdminRoom(payload)

    if (res.code !== 200) {
      ElMessage.error(res.message || '操作失败')
      return
    }

    ElMessage.success(dialog.editingId ? '会议室更新成功' : '会议室创建成功')
    dialog.visible = false
    await loadTable()
  } finally {
    dialog.submitting = false
  }
}

const handleDelete = async (row) => {
  const confirmed = await ElMessageBox.confirm(
    `确定删除会议室“${row.name}”吗？`,
    '删除确认',
    { type: 'warning' }
  ).catch(() => false)

  if (!confirmed) return

  const res = await deleteAdminRoom(row.id)
  if (res.code !== 200) {
    ElMessage.error(res.message || '删除失败')
    return
  }

  ElMessage.success('会议室删除成功')
  if (tableData.value.length === 1 && pagination.current > 1) {
    pagination.current -= 1
  }
  loadTable()
}

const statusTagType = (status) => {
  if (status === 'AVAILABLE') return 'success'
  if (status === 'UNAVAILABLE') return 'warning'
  return 'info'
}

const statusText = (status) => {
  if (status === 'AVAILABLE') return '可用'
  if (status === 'UNAVAILABLE') return '不可用'
  return '维护中'
}

const getVisibleEquipment = (equipmentNames = []) => equipmentNames.slice(0, 2)

const getHiddenEquipmentCount = (equipmentNames = []) => Math.max(equipmentNames.length - 2, 0)

onMounted(loadTable)
</script>

<style scoped>
.section-title {
  font-size: clamp(1.25rem, 1.05rem + 0.4vw, 1.7rem);
}

.metric-strip {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-bottom: 18px;
}

.query-grid {
  display: grid;
  grid-template-columns: 1.3fr 0.8fr;
  gap: 8px 16px;
}

.query-actions {
  margin-top: 8px;
}

.table-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.pager {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
}

.equipment-cell {
  min-width: 0;
}

.equipment-tags {
  display: flex;
  flex-wrap: nowrap;
  gap: 6px;
  overflow: hidden;
}

.dialog-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px 16px;
}

.row-actions {
  display: flex;
  align-items: center;
  gap: 8px;
  white-space: nowrap;
}

.field-tip {
  margin-top: 6px;
  color: var(--text-sub);
  font-size: 0.84rem;
  line-height: 1.7;
}

@media (max-width: 768px) {
  .query-grid,
  .dialog-grid {
    grid-template-columns: 1fr;
  }
}
</style>
