<script setup>
import { computed, nextTick, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { chatWithAi, fetchAiStatus, recommendWithAi } from '@/api/ai'
import { useAuthStore } from '@/stores/auth'

const router = useRouter()
const auth = useAuthStore()

const visible = ref(false)
const activeTab = ref('chat')
const aiStatus = ref({ enabled: false, model: '', mode: 'rule' })
const isStudent = computed(() => auth.role === 'student')
const aiEnabled = computed(() => Boolean(aiStatus.value?.enabled))
const statusLabel = computed(() => (aiEnabled.value ? '大模型模式' : '规则模式'))

const messages = ref([
  {
    role: 'assistant',
    content: '你好，我是实验室 AI 助手。可以问我预约规则、实验室开放时间、设备、公告和你的预约状态；学生还可以让我帮你筛选合适的实验室。',
    sources: [],
    fallback: false,
  },
])
const chatInput = ref('')
const chatLoading = ref(false)
const chatBody = ref(null)

const quickPrompts = computed(() =>
  isStudent.value
    ? ['预约规则是什么？', '今天哪些实验室可预约？', '我的预约状态？', '计算机实验室 A201 有哪些设备？']
    : ['预约规则是什么？', '今天哪些实验室可预约？', '最近有什么公告？'],
)

const recForm = reactive({
  date: formatDate(new Date(Date.now() + 24 * 60 * 60 * 1000)),
  startTime: '',
  endTime: '',
  participantCount: 1,
  preference: '',
})
const recLoading = ref(false)
const recommendation = ref(null)

function formatDate(date) {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

function scrollToBottom() {
  nextTick(() => {
    if (chatBody.value) {
      chatBody.value.scrollTop = chatBody.value.scrollHeight
    }
  })
}

async function loadStatus() {
  try {
    const data = await fetchAiStatus()
    aiStatus.value = data || { enabled: false, model: '', mode: 'rule' }
  } catch {
    // 状态接口不可用时仍允许问答，后端会返回规则兜底
    aiStatus.value = { enabled: false, model: '', mode: 'rule' }
  }
}

async function sendChat(preset) {
  const content = (typeof preset === 'string' ? preset : chatInput.value).trim()
  if (!content || chatLoading.value) {
    return
  }
  messages.value.push({ role: 'user', content, sources: [], fallback: false })
  chatInput.value = ''
  chatLoading.value = true
  scrollToBottom()
  try {
    const data = await chatWithAi(content)
    messages.value.push({
      role: 'assistant',
      content: data?.answer || '暂时没有回答，请稍后再试。',
      sources: data?.sources || [],
      fallback: Boolean(data?.fallback),
    })
  } catch (error) {
    ElMessage.error(error?.message || 'AI 助手暂时不可用，请稍后重试')
    messages.value.push({
      role: 'assistant',
      content: '当前未能完成回答。你仍可以直接使用“实验室预约”页面查看实时时段，或稍后重试。',
      sources: [],
      fallback: true,
    })
  } finally {
    chatLoading.value = false
    scrollToBottom()
  }
}

async function recommend() {
  if (!recForm.date) {
    ElMessage.warning('请选择日期')
    return
  }
  if ((recForm.startTime && !recForm.endTime) || (!recForm.startTime && recForm.endTime)) {
    ElMessage.warning('开始时间和结束时间需同时填写')
    return
  }
  if (recForm.startTime && recForm.endTime && recForm.endTime <= recForm.startTime) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  recLoading.value = true
  try {
    recommendation.value = await recommendWithAi({
      date: recForm.date,
      participantCount: recForm.participantCount,
      startTime: recForm.startTime || null,
      endTime: recForm.endTime || null,
      preference: recForm.preference.trim(),
    })
  } catch (error) {
    ElMessage.error(error?.message || '推荐失败，请调整条件后重试')
  } finally {
    recLoading.value = false
  }
}

function goReserve(item, slot) {
  const query = { labId: item.labId, date: recForm.date }
  if (slot) {
    query.start = slot.start
    query.end = slot.end
  }
  visible.value = false
  router.push({ name: 'reservation-create', query })
}

function goLab(item) {
  visible.value = false
  router.push({ name: 'lab-detail', params: { id: item.labId } })
}

onMounted(loadStatus)
</script>

<template>
  <button class="ai-fab" type="button" aria-label="打开实验室 AI 助手" @click="visible = true">
    <span class="ai-fab-mark">AI</span>
    <span>实验室助手</span>
  </button>

  <el-drawer
    v-model="visible"
    size="min(520px, 94vw)"
    append-to-body
    class="ai-drawer"
    :with-header="true"
  >
    <template #header>
      <div class="ai-drawer-title">
        <span>实验室 AI 助手</span>
        <el-tag :type="aiEnabled ? 'success' : 'info'" effect="plain" round size="small">
          {{ statusLabel }}
        </el-tag>
      </div>
    </template>

    <div class="ai-assistant">
      <div class="ai-tabs">
        <button
          type="button"
          :class="['ai-tab', { active: activeTab === 'chat' }]"
          @click="activeTab = 'chat'"
        >
          智能问答
        </button>
        <button
          v-if="isStudent"
          type="button"
          :class="['ai-tab', { active: activeTab === 'recommend' }]"
          @click="activeTab = 'recommend'"
        >
          帮我选实验室
        </button>
      </div>

      <section v-if="activeTab === 'chat'" class="ai-panel ai-chat-panel">
        <div ref="chatBody" class="ai-messages" aria-live="polite">
          <div
            v-for="(message, index) in messages"
            :key="index"
            :class="['ai-message', `is-${message.role}`]"
          >
            <div class="ai-bubble">{{ message.content }}</div>
            <div v-if="message.role === 'assistant' && (message.sources?.length || message.fallback)" class="ai-meta">
              <el-tag v-if="message.fallback" size="small" type="warning" effect="plain">规则回答</el-tag>
              <el-tag v-for="source in message.sources" :key="source" size="small" type="info" effect="plain">
                {{ source }}
              </el-tag>
            </div>
          </div>
          <div v-if="chatLoading" class="ai-thinking">正在思考…</div>
        </div>

        <div class="ai-quick">
          <el-button
            v-for="prompt in quickPrompts"
            :key="prompt"
            size="small"
            round
            :disabled="chatLoading"
            @click="sendChat(prompt)"
          >
            {{ prompt }}
          </el-button>
        </div>

        <div class="ai-composer">
          <el-input
            v-model="chatInput"
            type="textarea"
            :rows="2"
            maxlength="500"
            resize="none"
            placeholder="问我预约规则、开放时间、我的预约……（Shift+Enter 换行）"
            @keydown.enter.exact.prevent="sendChat()"
          />
          <el-button
            type="primary"
            :loading="chatLoading"
            :disabled="!chatInput.trim()"
            @click="sendChat()"
          >
            发送
          </el-button>
        </div>
      </section>

      <section v-else class="ai-panel ai-rec-panel">
        <div class="ai-rec-form">
          <div class="ai-form-row">
            <label>预约日期</label>
            <el-date-picker
              v-model="recForm.date"
              type="date"
              value-format="YYYY-MM-DD"
              placeholder="选择日期"
              style="width: 100%"
            />
          </div>
          <div class="ai-form-row ai-form-row-split">
            <div>
              <label>开始时间（可选）</label>
              <el-time-select
                v-model="recForm.startTime"
                start="08:00"
                end="22:00"
                step="00:30"
                clearable
                placeholder="不限"
                style="width: 100%"
              />
            </div>
            <div>
              <label>结束时间（可选）</label>
              <el-time-select
                v-model="recForm.endTime"
                start="08:00"
                end="22:00"
                step="00:30"
                clearable
                placeholder="不限"
                style="width: 100%"
              />
            </div>
          </div>
          <div class="ai-form-row">
            <label>参与人数</label>
            <el-input-number v-model="recForm.participantCount" :min="1" :max="500" style="width: 100%" />
          </div>
          <div class="ai-form-row">
            <label>设备 / 实验偏好（可选）</label>
            <el-input
              v-model="recForm.preference"
              maxlength="200"
              placeholder="例如：投影、计算机、示波器"
              clearable
            />
          </div>
          <el-button type="primary" :loading="recLoading" style="width: 100%" @click="recommend">
            开始推荐
          </el-button>
        </div>

        <div v-if="recommendation" class="ai-rec-results">
          <div class="ai-rec-summary">
            <el-tag v-if="recommendation.fallback" size="small" type="info" effect="plain">规则推荐</el-tag>
            <p>{{ recommendation.summary }}</p>
          </div>

          <el-empty v-if="!recommendation.items?.length" description="当前条件没有合适的实验室" :image-size="60" />

          <article v-for="item in recommendation.items" :key="item.labId" class="ai-rec-card">
            <div class="ai-rec-head">
              <div>
                <strong>{{ item.name }}</strong>
                <span class="ai-rec-sub">{{ item.location }} · 可容纳 {{ item.capacity }} 人</span>
              </div>
              <el-tag round effect="plain">匹配分 {{ item.score }}</el-tag>
            </div>
            <ul class="ai-rec-reasons">
              <li v-for="reason in item.reasons" :key="reason">{{ reason }}</li>
            </ul>
            <div class="ai-rec-slots">
              <el-button
                v-for="slot in item.availableSlots"
                :key="`${slot.start}-${slot.end}`"
                size="small"
                type="primary"
                plain
                @click="goReserve(item, slot)"
              >
                {{ slot.start }}-{{ slot.end }}
              </el-button>
            </div>
            <div class="ai-rec-actions">
              <el-button link type="primary" @click="goLab(item)">查看实验室</el-button>
              <el-button link type="primary" @click="goReserve(item)">去预约</el-button>
            </div>
          </article>
        </div>
        <p v-else class="ai-rec-hint">
          推荐由容量、开放时段、空闲时段与设备匹配规则计算；大模型仅用于生成推荐说明，不会自动提交预约。
        </p>
      </section>
    </div>
  </el-drawer>
</template>

<style scoped>
.ai-fab {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 1500;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px 8px 8px;
  border: 0;
  border-radius: 999px;
  background: #142b5f;
  color: #fff;
  box-shadow: 0 8px 24px rgba(20, 43, 95, 0.28);
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.ai-fab:hover {
  transform: translateY(-2px);
  box-shadow: 0 12px 28px rgba(20, 43, 95, 0.35);
}

.ai-fab-mark {
  display: grid;
  width: 30px;
  height: 30px;
  place-items: center;
  border-radius: 50%;
  background: #3b82f6;
  font-size: 12px;
  font-weight: 700;
  letter-spacing: 0.03em;
}

.ai-assistant {
  display: flex;
  flex-direction: column;
  height: calc(100vh - 120px);
  min-height: 420px;
}

.ai-tabs {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
  padding: 4px;
  border-radius: 10px;
  background: #f1f5fb;
}

.ai-tab {
  flex: 1;
  padding: 8px 10px;
  border: 0;
  border-radius: 8px;
  background: transparent;
  color: #64748b;
  font: inherit;
  font-size: 13px;
  cursor: pointer;
}

.ai-tab.active {
  background: #fff;
  color: #142b5f;
  font-weight: 600;
  box-shadow: 0 1px 6px rgba(15, 23, 42, 0.08);
}

.ai-panel {
  flex: 1;
  min-height: 0;
}

.ai-chat-panel {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.ai-messages {
  flex: 1;
  min-height: 0;
  overflow-y: auto;
  padding: 4px 4px 6px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ai-message {
  display: flex;
  max-width: 92%;
  flex-direction: column;
  gap: 5px;
}

.ai-message.is-assistant {
  align-self: flex-start;
  align-items: flex-start;
}

.ai-message.is-user {
  align-self: flex-end;
  align-items: flex-end;
}

.ai-bubble {
  padding: 10px 12px;
  border-radius: 12px;
  font-size: 13px;
  line-height: 1.65;
  white-space: pre-wrap;
  word-break: break-word;
}

.is-assistant .ai-bubble {
  border-bottom-left-radius: 4px;
  background: #f3f6fb;
  color: #1f2937;
}

.is-user .ai-bubble {
  border-bottom-right-radius: 4px;
  background: #2563eb;
  color: #fff;
}

.ai-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 5px;
}

.ai-thinking {
  align-self: flex-start;
  color: #94a3b8;
  font-size: 12px;
  padding: 4px 2px;
}

.ai-quick {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  max-height: 78px;
  overflow-y: auto;
}

.ai-quick :deep(.el-button + .el-button) {
  margin-left: 0;
}

.ai-composer {
  display: flex;
  align-items: flex-end;
  gap: 8px;
  padding-top: 8px;
  border-top: 1px solid #edf2f8;
}

.ai-composer :deep(.el-textarea) {
  flex: 1;
}

.ai-rec-panel {
  overflow-y: auto;
  padding-right: 2px;
}

.ai-rec-form {
  display: grid;
  gap: 10px;
}

.ai-form-row {
  display: grid;
  gap: 5px;
}

.ai-form-row label {
  color: #64748b;
  font-size: 12px;
}

.ai-form-row-split {
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.ai-form-row-split > div {
  display: grid;
  gap: 5px;
}

.ai-rec-results {
  display: grid;
  gap: 10px;
  margin-top: 14px;
}

.ai-rec-summary {
  display: grid;
  gap: 6px;
  padding: 10px 12px;
  border-radius: 10px;
  background: #f7faff;
  color: #334155;
  font-size: 13px;
  line-height: 1.6;
}

.ai-rec-summary p {
  margin: 0;
}

.ai-rec-card {
  padding: 12px;
  border: 1px solid #e7eef8;
  border-radius: 12px;
  background: #fff;
}

.ai-rec-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 10px;
}

.ai-rec-head strong {
  display: block;
  font-size: 14px;
  color: #1f2937;
}

.ai-rec-sub {
  display: block;
  margin-top: 3px;
  color: #7b8798;
  font-size: 12px;
}

.ai-rec-reasons {
  margin: 8px 0;
  padding-left: 18px;
  color: #516074;
  font-size: 12px;
  line-height: 1.7;
}

.ai-rec-slots {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 4px;
}

.ai-rec-slots :deep(.el-button + .el-button) {
  margin-left: 0;
}

.ai-rec-actions {
  display: flex;
  justify-content: flex-end;
  gap: 2px;
  margin-top: 4px;
}

.ai-rec-hint {
  color: #94a3b8;
  font-size: 12px;
  line-height: 1.7;
}

@media (max-width: 640px) {
  .ai-fab {
    right: 16px;
    bottom: 16px;
  }

  .ai-assistant {
    height: calc(100vh - 110px);
  }
}
</style>

<style>
.ai-drawer .el-drawer__header {
  margin-bottom: 0;
  padding: 18px 20px 12px;
  border-bottom: 1px solid #edf2f8;
}

.ai-drawer .el-drawer__body {
  padding: 14px 18px 16px;
  overflow: hidden;
}

.ai-drawer-title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  width: 100%;
  font-size: 16px;
  font-weight: 700;
  color: #142b5f;
}
</style>
