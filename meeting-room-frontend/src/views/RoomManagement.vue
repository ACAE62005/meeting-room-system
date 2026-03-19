<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div class="toolbar">
          <span class="title">会议室管理</span>
          <el-button type="primary" @click="openCreateDialog">新增会议室</el-button>
        </div>
      </template>

      <el-form :inline="true" :model="query" class="query-form">
        <el-form-item label="关键词">
          <el-input v-model="query.keyword" placeholder="会议室名称 / 位置" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" placeholder="全部" clearable style="width: 140px">
            <el-option label="可用" value="AVAILABLE" />
            <el-option label="不可用" value="UNAVAILABLE" />
            <el-option label="维护中" value="MAINTENANCE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSearch">搜索</el-button>
          <el-button @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>

      <el-table v-loading="loading" :data="tableData" border>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="name" label="名称" min-width="200" />
        <el-table-column prop="capacity" label="容量" width="100" />
        <el-table-column prop="location" label="位置" min-width="220" />
        <el-table-column label="设备信息" min-width="220">
          <template #default="{ row }">
            <div class="equipment-tags">
              <el-tag
                v-for="item in row.equipmentNames || []"
                :key="`${row.id}-${item}`"
                size="small"
                effect="plain"
              >
                {{ item }}
              </el-tag>
              <span v-if="!(row.equipmentNames || []).length" class="empty-text">未填写</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="140">
          <template #default="{ row }">
            <el-tag :type="statusTagType(row.status)">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="180" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEditDialog(row)">编辑</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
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

    <el-dialog v-model="dialog.visible" :title="dialog.title" width="580px" @closed="resetForm">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-form-item label="名称" prop="name">
          <el-input v-model="form.name" placeholder="请输入会议室名称" />
        </el-form-item>
        <el-form-item label="容量" prop="capacity">
          <el-input-number v-model="form.capacity" :min="1" :max="1000" />
        </el-form-item>
        <el-form-item label="位置" prop="location">
          <el-input v-model="form.location" placeholder="请输入会议室位置" />
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%">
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
            style="width: 100%"
            placeholder="可多选，也可直接输入设备名称后回车"
          >
            <el-option
              v-for="item in equipmentOptions"
              :key="item"
              :label="item"
              :value="item"
            />
          </el-select>
          <div class="field-tip">建议填写投影仪、白板、显示器、视频会议等常用设备。</div>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialog.visible = false">取消</el-button>
        <el-button type="primary" :loading="dialog.submitting" @click="submitForm">确认</el-button>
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

onMounted(loadTable)
</script>

<style scoped>
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.title {
  font-size: 16px;
  font-weight: 600;
}

.query-form {
  margin-bottom: 12px;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.equipment-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.empty-text {
  color: #8b98a7;
}

.field-tip {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.6;
  color: #7a8b9a;
}
</style>
