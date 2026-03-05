<template>
  <page-container>
    <template #header>
      <app-header />
    </template>

    <el-space direction="vertical" fill :size="16" style="width: 100%">
      <el-card shadow="never">
        <template #header>
          <div class="card-title">Reservation Form</div>
        </template>

        <el-form ref="formRef" :model="form" :rules="rules" label-width="110px">
          <el-form-item label="User ID" prop="userId">
            <el-input-number v-model="form.userId" :min="1" controls-position="right" />
          </el-form-item>

          <el-form-item label="Meeting Room" prop="roomId">
            <el-select v-model="form.roomId" placeholder="Select room" @change="handleRoomChange">
              <el-option
                v-for="item in roomOptions"
                :key="item.id"
                :label="`${item.name} (Capacity: ${item.capacity})`"
                :value="item.id"
              />
            </el-select>
          </el-form-item>

          <el-form-item label="Time Slot" prop="timeSlotId">
            <el-select
              v-model="form.timeSlotId"
              placeholder="Select room first"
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
            <el-button type="primary" :loading="submitting" @click="submitReservation">Submit</el-button>
            <el-button @click="resetForm">Reset</el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <el-card shadow="never">
        <template #header>
          <div class="card-title">Available Slots For Selected Room</div>
        </template>
        <el-table :data="slotOptions" border v-loading="slotLoading">
          <el-table-column prop="id" label="Slot ID" width="100" />
          <el-table-column prop="startTime" label="Start Time" min-width="220" />
          <el-table-column prop="endTime" label="End Time" min-width="220" />
          <el-table-column prop="status" label="Status" width="100" />
        </el-table>
      </el-card>
    </el-space>
  </page-container>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute } from 'vue-router'
import { getRoomList, getTimeSlots } from '../api/room'
import { createReservation } from '../api/reservation'
import AppHeader from '../components/AppHeader.vue'
import PageContainer from '../components/PageContainer.vue'

const route = useRoute()
const formRef = ref()

const roomOptions = ref([])
const slotOptions = ref([])
const slotLoading = ref(false)
const submitting = ref(false)

const form = reactive({
  userId: null,
  roomId: null,
  timeSlotId: null
})

const rules = {
  userId: [{ required: true, message: 'Please input user ID', trigger: 'blur' }],
  roomId: [{ required: true, message: 'Please select room', trigger: 'change' }],
  timeSlotId: [{ required: true, message: 'Please select time slot', trigger: 'change' }]
}

const loadRooms = async () => {
  try {
    const res = await getRoomList()
    roomOptions.value = res.data || []
  } catch (error) {
    ElMessage.error('Failed to load rooms')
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
    ElMessage.error('Failed to load available slots')
  } finally {
    slotLoading.value = false
  }
}

const handleRoomChange = async (roomId) => {
  form.timeSlotId = null
  await loadSlotsByRoom(roomId)
}

const submitReservation = async () => {
  const valid = await formRef.value.validate().catch(() => false)
  if (!valid) return

  submitting.value = true
  try {
    const res = await createReservation({
      userId: form.userId,
      roomId: form.roomId,
      timeSlotId: form.timeSlotId
    })

    if (res.code === 200 && res.data) {
      ElMessage.success('Reservation created')
      await loadSlotsByRoom(form.roomId)
      form.timeSlotId = null
      return
    }
    ElMessage.error(res.message || 'Reservation failed')
  } catch (error) {
    ElMessage.error('Reservation failed, please try again')
  } finally {
    submitting.value = false
  }
}

const resetForm = () => {
  formRef.value?.resetFields()
  slotOptions.value = []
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
</script>

<style scoped>
.card-title {
  font-size: 16px;
  font-weight: 600;
}
</style>
