<template>
  <div v-loading="loading" class="take-page">
    <template v-if="paper">
      <div class="take-header">
        <div class="header-left">
          <div class="paper-title">
            {{ paper.title }}
            <el-tag size="small" :type="paper.attemptNo === 2 ? 'warning' : 'primary'" effect="light">
              {{ paper.attemptNo === 2 ? '补考' : '首考' }}
            </el-tag>
          </div>
          <div class="paper-desc">{{ paper.description || '请认真作答，交卷后不可修改。' }}</div>
        </div>
        <div class="header-right">
          <div class="progress-box">
            <span class="progress-label">已答</span>
            <span class="progress-value">{{ answeredCount }} / {{ paper.questions.length }}</span>
          </div>
          <div class="timer-box" :class="{ urgent: remainingSeconds <= 300 }">
            <span class="timer-label">剩余时间</span>
            <span class="timer-value">{{ formatDuration(remainingSeconds) }}</span>
          </div>
          <el-button type="primary" :loading="submitting" @click="handleManualSubmit">交 卷</el-button>
        </div>
      </div>

      <div class="question-list">
        <el-card v-for="(question, index) in paper.questions" :key="question.id" shadow="never" class="question-card">
          <div class="question-head">
            <div class="question-title">
              <span class="question-index">第 {{ index + 1 }} 题</span>
              <el-tag size="small" :type="question.questionType === 'JUDGE' ? 'info' : question.questionType === 'MULTI' ? 'warning' : ''">
                {{ questionTypeLabel(question.questionType) }}
              </el-tag>
              <el-tag size="small" type="success" effect="plain">{{ question.score }} 分</el-tag>
            </div>
            <span v-if="isAnswered(question.id)" class="saved-badge">已作答</span>
            <span v-else class="unanswered-badge">未作答</span>
          </div>
          <div class="question-content">{{ question.content }}</div>

          <template v-if="question.questionType === 'MULTI'">
            <el-checkbox-group
              :model-value="toMultiArray(answers[String(question.id)])"
              class="option-group"
              @change="(values: any) => handleMultiChange(question, values)"
            >
              <el-checkbox v-for="option in question.options" :key="option.key" :value="option.key" border class="option-item">
                <span class="option-text">{{ option.key }}. {{ option.label }}</span>
              </el-checkbox>
            </el-checkbox-group>
            <div class="question-tip">多选题：少选、错选均不得分</div>
          </template>
          <template v-else>
            <el-radio-group
              v-model="answers[String(question.id)]"
              class="option-group"
              @change="(value: any) => handleSingleChange(question, value)"
            >
              <el-radio v-for="option in question.options" :key="option.key" :value="option.key" border class="option-item">
                <span class="option-text">{{ option.key }}. {{ option.label }}</span>
              </el-radio>
            </el-radio-group>
            <div v-if="question.questionType === 'JUDGE'" class="question-tip">判断题：请选择“是”或“否”</div>
          </template>
        </el-card>
      </div>

      <div class="bottom-bar">
        <span class="bottom-tip">交卷后不可修改答案；倒计时结束将自动交卷。</span>
        <el-button type="primary" size="large" :loading="submitting" @click="handleManualSubmit">交 卷</el-button>
      </div>
    </template>

    <el-empty v-else-if="!loading" description="未找到答题信息">
      <el-button type="primary" @click="goBack">返回我的考试</el-button>
    </el-empty>
  </div>
</template>

<script setup name="ExamTake" lang="ts">
import { useRoute, useRouter } from 'vue-router';
import { getTakePaper, saveAnswer, submitExam } from '@/api/exam/my';
import { formatDuration, questionTypeLabel } from '../../constants';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const route = useRoute();
const router = useRouter();

const recordId = computed(() => String(route.query.recordId || ''));
const loading = ref(true);
const submitting = ref(false);
const submitted = ref(false);
const paper = ref<any>(null);
const answers = reactive<Record<string, string>>({});
const remainingSeconds = ref(0);

let clockTimer: ReturnType<typeof setInterval> | undefined;
let deadlineTimestamp = 0;
let offsetMs = 0;
let autoTriggered = false;
const debounceTimers = new Map<string, ReturnType<typeof setTimeout>>();
const pendingSaves = new Map<string, string>();

const parseTime = (value?: string) => {
  if (!value) return 0;
  return new Date(value.replace(/-/g, '/')).getTime();
};

const toMultiArray = (value?: string) => {
  if (!value) return [];
  return value.split('').filter(Boolean);
};

const isAnswered = (questionId: string | number) => {
  return Boolean(answers[String(questionId)]);
};

const answeredCount = computed(() => {
  if (!paper.value) return 0;
  return paper.value.questions.filter((q: any) => Boolean(answers[String(q.id)])).length;
});

const clearDebounce = () => {
  debounceTimers.forEach((timer) => clearTimeout(timer));
  debounceTimers.clear();
};

const scheduleSave = (questionId: string | number, value: string) => {
  const key = String(questionId);
  const currentId = recordId.value;
  const existing = debounceTimers.get(key);
  if (existing) clearTimeout(existing);
  pendingSaves.set(key, value);
  const timer = setTimeout(async () => {
    debounceTimers.delete(key);
    pendingSaves.delete(key);
    try {
      await saveAnswer({ recordId: currentId, questionId: key, answer: value });
    } catch (e) {
      // 保存失败由请求拦截器提示；交卷时后端会按数据库/已保存答案判分
    }
  }, 400);
  debounceTimers.set(key, timer);
};

const handleSingleChange = (question: any, value: string) => {
  answers[String(question.id)] = value || '';
  scheduleSave(question.id, value || '');
};

const handleMultiChange = (question: any, values: string[]) => {
  const value = [...(values || [])].sort().join('');
  answers[String(question.id)] = value;
  scheduleSave(question.id, value);
};

const flushPendingSaves = async () => {
  clearDebounce();
  const currentId = recordId.value;
  const entries = Array.from(pendingSaves.entries());
  pendingSaves.clear();
  for (const [questionId, value] of entries) {
    try {
      await saveAnswer({ recordId: currentId, questionId, answer: value });
    } catch (e) {
      // 忽略单题保存失败，继续交卷
    }
  }
};

const goBack = () => {
  router.replace('/exam/my');
};

const updateRemaining = () => {
  if (!deadlineTimestamp) return;
  const seconds = Math.max(0, Math.floor((deadlineTimestamp - (Date.now() + offsetMs)) / 1000));
  remainingSeconds.value = seconds;
  if (seconds <= 0 && !autoTriggered && !submitted.value) {
    autoTriggered = true;
    doSubmit(true);
  }
};

const startClock = () => {
  if (clockTimer) clearInterval(clockTimer);
  updateRemaining();
  clockTimer = setInterval(updateRemaining, 500);
};

const loadPaper = async () => {
  if (!recordId.value) {
    loading.value = false;
    return;
  }
  loading.value = true;
  try {
    const res: any = await getTakePaper(recordId.value);
    const data = res.data;
    if (!data) {
      loading.value = false;
      return;
    }
    paper.value = data;
    Object.keys(answers).forEach((key) => delete answers[key]);
    const saved = data.savedAnswers || {};
    for (const q of data.questions || []) {
      const key = String(q.id);
      answers[key] = saved[key] || '';
    }
    offsetMs = Number(data.serverTime || Date.now()) - Date.now();
    deadlineTimestamp = parseTime(data.deadlineTime);
    remainingSeconds.value = Number(data.remainingSeconds || 0);
    loading.value = false;
    if (remainingSeconds.value <= 0) {
      autoTriggered = true;
      doSubmit(true);
    } else {
      startClock();
    }
  } catch (e) {
    loading.value = false;
    goBack();
  }
};

const doSubmit = async (auto: boolean) => {
  if (submitted.value || submitting.value) return;
  submitting.value = true;
  if (clockTimer) {
    clearInterval(clockTimer);
    clockTimer = undefined;
  }
  try {
    await flushPendingSaves();
    const res: any = await submitExam(recordId.value);
    submitted.value = true;
    const data = res.data || {};
    const scoreText = data.score !== undefined ? `，得分 ${data.score} 分` : '';
    proxy?.$modal.msgSuccess((auto ? '考试已超时，系统已自动交卷' : '交卷成功') + scoreText);
    router.replace({ path: '/exam/my/detail', query: { recordId: recordId.value } });
  } catch (e) {
    submitting.value = false;
    if (auto) {
      // 自动交卷失败（如后端已由定时任务交卷），尝试回列表/详情
      setTimeout(() => {
        router.replace('/exam/my');
      }, 800);
    }
  }
};

const handleManualSubmit = async () => {
  if (submitting.value || submitted.value) return;
  const unanswered = paper.value ? paper.value.questions.length - answeredCount.value : 0;
  const message =
    unanswered > 0
      ? `还有 ${unanswered} 道题未作答，确认交卷吗？交卷后无法修改答案。`
      : '所有题目均已作答，确认交卷吗？交卷后无法修改答案。';
  try {
    await proxy?.$modal.confirm(message);
  } catch (e) {
    return;
  }
  await doSubmit(false);
};

onMounted(() => {
  loadPaper();
});

onBeforeUnmount(() => {
  if (clockTimer) clearInterval(clockTimer);
  clearDebounce();
});
</script>

<style scoped>
.take-page {
  min-height: calc(100vh - 120px);
  padding: 12px 16px 80px;
}

.take-header {
  position: sticky;
  top: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 16px;
  padding: 14px 18px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  background: var(--el-bg-color);
  box-shadow: var(--el-box-shadow-light);
}

.header-left {
  min-width: 0;
}

.paper-title {
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 700;
  font-size: 18px;
  color: var(--el-text-color-primary);
}

.paper-desc {
  margin-top: 6px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.header-right {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  gap: 20px;
}

.progress-box,
.timer-box {
  display: flex;
  flex-direction: column;
  align-items: center;
  line-height: 1.4;
}

.progress-label,
.timer-label {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.progress-value {
  font-weight: 700;
  font-size: 16px;
  color: var(--el-color-primary);
}

.timer-value {
  font-weight: 800;
  font-size: 20px;
  color: var(--el-color-primary);
  font-variant-numeric: tabular-nums;
}

.timer-box.urgent .timer-value {
  color: var(--el-color-danger);
}

.question-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.question-card :deep(.el-card__body) {
  padding: 16px 18px;
}

.question-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 10px;
}

.question-title {
  display: flex;
  align-items: center;
  gap: 8px;
}

.question-index {
  font-weight: 700;
  color: var(--el-text-color-primary);
}

.saved-badge {
  color: var(--el-color-success);
  font-size: 12px;
}

.unanswered-badge {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.question-content {
  margin-bottom: 12px;
  color: var(--el-text-color-primary);
  font-size: 15px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.option-group {
  display: flex;
  flex-direction: column;
  align-items: stretch;
  gap: 8px;
  width: 100%;
}

.option-item {
  display: flex;
  align-items: flex-start;
  width: 100%;
  height: auto;
  margin-right: 0;
  padding: 8px 12px;
  white-space: normal;
}

.option-item :deep(.el-radio__label),
.option-item :deep(.el-checkbox__label) {
  padding-left: 8px;
  line-height: 1.6;
  white-space: normal;
}

.option-text {
  word-break: break-word;
}

.question-tip {
  margin-top: 8px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.bottom-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 18px;
  padding: 12px 18px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
  background: var(--el-bg-color);
}

.bottom-tip {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

@media (max-width: 900px) {
  .take-header {
    flex-direction: column;
    align-items: flex-start;
  }

  .header-right {
    width: 100%;
    justify-content: space-between;
  }
}
</style>
