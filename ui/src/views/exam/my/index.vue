<template>
  <div class="p-2 my-exam-page">
    <div class="page-header">
      <div>
        <h2 class="page-title">我的考试</h2>
        <div class="page-subtitle">开放时间内可进入考试；首次不及格可在交卷后 3 小时内补考一次，补考成绩为最终成绩。</div>
      </div>
      <el-button icon="Refresh" :loading="loading" @click="getList">刷新列表</el-button>
    </div>

    <div v-loading="loading" class="exam-list">
      <el-empty v-if="!loading && examList.length === 0" description="暂时没有可参加的考试" />

      <el-row :gutter="16">
        <el-col v-for="item in examList" :key="item.paperId" :xs="24" :md="12" :xl="8" class="exam-col">
          <el-card shadow="hover" class="exam-card">
            <template #header>
              <div class="card-head">
                <span class="exam-title" :title="item.title">{{ item.title }}</span>
                <el-tag :type="displayStatusTag(item.displayStatus)" effect="light">
                  {{ displayStatusLabel(item.displayStatus) }}
                </el-tag>
              </div>
            </template>

            <div class="exam-desc">{{ item.description || '暂无考试说明' }}</div>

            <div class="exam-meta">
              <div class="meta-row">
                <span class="meta-label">开放时间</span>
                <span class="meta-value">{{ item.openStartTime }} ~ {{ item.openEndTime }}</span>
              </div>
              <div class="meta-row">
                <span class="meta-label">答题时长</span>
                <span class="meta-value">{{ item.durationMinutes }} 分钟</span>
              </div>
              <div class="meta-row">
                <span class="meta-label">总分 / 及格</span>
                <span class="meta-value">{{ item.totalScore }} 分 / {{ item.passScore }} 分</span>
              </div>
            </div>

            <div class="exam-score-panel">
              <template v-if="item.displayStatus === 'IN_PROGRESS' || item.displayStatus === 'RETAKE_IN_PROGRESS'">
                <div class="countdown-line">
                  <span>剩余作答时间</span>
                  <span class="countdown" :class="{ urgent: remainingToDeadline(item) <= 300 }">
                    {{ formatDuration(remainingToDeadline(item)) }}
                  </span>
                </div>
              </template>
              <template v-else-if="item.displayStatus === 'RETAKE_AVAILABLE'">
                <div class="countdown-line">
                  <span>补考截止：{{ item.retakeDeadline }}</span>
                  <span class="countdown" :class="{ urgent: remainingRetake(item) <= 600 }">
                    {{ formatDuration(remainingRetake(item)) }}
                  </span>
                </div>
                <div class="score-tip">首考 {{ item.firstScore ?? 0 }} 分，未达到及格分 {{ item.passScore }}，可参加一次补考。</div>
              </template>
              <template v-else-if="item.displayStatus === 'PASSED' || item.displayStatus === 'FAILED'">
                <div class="score-line">
                  <span>最终成绩</span>
                  <span class="final-score" :class="item.displayStatus === 'PASSED' ? 'pass' : 'fail'">
                    {{ item.finalScore ?? item.firstScore ?? 0 }} 分
                  </span>
                </div>
                <div class="score-tip">
                  首考 {{ item.firstScore ?? '-' }} 分<template v-if="item.retakeScore !== null && item.retakeScore !== undefined">
                    · 补考 {{ item.retakeScore }} 分</template
                  >
                </div>
              </template>
              <template v-else-if="item.displayStatus === 'ABSENT'">
                <div class="score-line">
                  <span>{{ item.firstScore !== null && item.firstScore !== undefined ? '补考缺考' : '首次缺考' }}</span>
                  <span class="final-score fail">{{ item.finalScore ?? 0 }} 分</span>
                </div>
                <div v-if="item.firstScore !== null && item.firstScore !== undefined" class="score-tip">
                  首考成绩 {{ item.firstScore }} 分，保留首考作答记录。
                </div>
              </template>
              <template v-else-if="item.displayStatus === 'NOT_STARTED'">
                <div class="score-tip">考试尚未开始，请在 {{ item.openStartTime }} 后进入。</div>
              </template>
              <template v-else>
                <div class="score-tip">考试开放中，尚未开始作答，点击下方按钮开始考试。</div>
              </template>
            </div>

            <template #footer>
              <div class="card-footer">
                <el-button
                  v-if="item.displayStatus === 'AVAILABLE'"
                  type="primary"
                  icon="EditPen"
                  @click="handleStart(item)"
                >
                  开始考试
                </el-button>
                <el-button
                  v-else-if="item.displayStatus === 'RETAKE_AVAILABLE'"
                  type="warning"
                  icon="RefreshRight"
                  @click="handleStart(item)"
                >
                  参加补考
                </el-button>
                <el-button
                  v-else-if="item.displayStatus === 'IN_PROGRESS' || item.displayStatus === 'RETAKE_IN_PROGRESS'"
                  type="warning"
                  icon="EditPen"
                  @click="handleStart(item)"
                >
                  {{ item.displayStatus === 'RETAKE_IN_PROGRESS' ? '继续补考' : '继续考试' }}
                </el-button>
                <el-button v-else-if="item.displayStatus === 'NOT_STARTED'" disabled>尚未开始</el-button>
                <el-button
                  v-else-if="item.recordId"
                  type="primary"
                  plain
                  icon="Document"
                  @click="goDetail(item)"
                >
                  查看成绩详情
                </el-button>
                <el-button v-else disabled>缺考无作答记录</el-button>
              </div>
            </template>
          </el-card>
        </el-col>
      </el-row>
    </div>
  </div>
</template>

<script setup name="MyExam" lang="ts">
import { useRouter } from 'vue-router';
import { listMyExam, startExam } from '@/api/exam/my';
import { displayStatusLabel, displayStatusTag, formatDuration } from '../constants';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const router = useRouter();

const loading = ref(false);
const examList = ref<any[]>([]);
const offsetMs = ref(0);
const tick = ref(0);
let timer: ReturnType<typeof setInterval> | undefined;
let lastRefreshAt = 0;

const parseTime = (value?: string) => {
  if (!value) return 0;
  return new Date(value.replace(/-/g, '/')).getTime();
};

const serverNow = () => Date.now() + offsetMs.value;

const remainingSecondsTo = (target?: string) => {
  if (!target) return 0;
  // 读取 tick 以驱动视图每秒更新
  // eslint-disable-next-line no-unused-expressions
  tick.value;
  return Math.max(0, Math.floor((parseTime(target) - serverNow()) / 1000));
};

const remainingToDeadline = (item: any) => remainingSecondsTo(item.deadlineTime);
const remainingRetake = (item: any) => remainingSecondsTo(item.retakeDeadline);

const getList = async () => {
  loading.value = true;
  try {
    const res: any = await listMyExam();
    examList.value = res.data || [];
    if (examList.value.length > 0 && examList.value[0].serverTime) {
      offsetMs.value = Number(examList.value[0].serverTime) - Date.now();
    }
  } finally {
    loading.value = false;
  }
};

const handleStart = async (item: any) => {
  if (item.displayStatus === 'AVAILABLE') {
    await proxy?.$modal.confirm(`确认开始考试「${item.title}」吗？答题时长 ${item.durationMinutes} 分钟，开始后计时不会暂停。`);
  } else if (item.displayStatus === 'RETAKE_AVAILABLE') {
    await proxy?.$modal.confirm(`确认开始补考「${item.title}」吗？补考机会仅有一次，请准备好后再开始。`);
  }
  try {
    const res: any = await startExam(item.paperId);
    const data = res.data || {};
    if (data.recordId) {
      router.push({ path: '/exam/my/take', query: { recordId: data.recordId } });
    }
  } catch (e) {
    await getList();
  }
};

const goDetail = (item: any) => {
  router.push({ path: '/exam/my/detail', query: { recordId: item.recordId } });
};

const checkExpired = () => {
  const now = Date.now();
  if (now - lastRefreshAt < 5000) return;
  const expired = examList.value.some((item) => {
    if (item.displayStatus === 'RETAKE_AVAILABLE' && remainingRetake(item) <= 0) return true;
    if ((item.displayStatus === 'IN_PROGRESS' || item.displayStatus === 'RETAKE_IN_PROGRESS') && remainingToDeadline(item) <= 0) {
      return true;
    }
    return false;
  });
  if (expired) {
    lastRefreshAt = now;
    getList();
  }
};

onMounted(() => {
  getList();
  timer = setInterval(() => {
    tick.value += 1;
    checkExpired();
  }, 1000);
});

onBeforeUnmount(() => {
  if (timer) clearInterval(timer);
});
</script>

<style scoped>
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.page-title {
  margin: 0 0 6px;
  font-size: 20px;
  font-weight: 700;
  color: var(--el-text-color-primary);
}

.page-subtitle {
  color: var(--el-text-color-secondary);
  font-size: 13px;
  line-height: 1.6;
}

.exam-list {
  min-height: 200px;
}

.exam-col {
  margin-bottom: 16px;
}

.exam-card {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.exam-card :deep(.el-card__body) {
  display: flex;
  flex: 1;
  flex-direction: column;
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.exam-title {
  overflow: hidden;
  font-weight: 700;
  font-size: 16px;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.exam-desc {
  min-height: 40px;
  margin-bottom: 12px;
  color: var(--el-text-color-regular);
  font-size: 13px;
  line-height: 1.6;
}

.exam-meta {
  padding: 10px 12px;
  border-radius: 6px;
  background: var(--el-fill-color-light);
}

.meta-row {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  padding: 3px 0;
  font-size: 13px;
}

.meta-label {
  flex-shrink: 0;
  color: var(--el-text-color-secondary);
}

.meta-value {
  text-align: right;
  color: var(--el-text-color-primary);
}

.exam-score-panel {
  flex: 1;
  margin-top: 12px;
  padding: 10px 12px;
  border: 1px dashed var(--el-border-color);
  border-radius: 6px;
}

.countdown-line,
.score-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 10px;
  font-size: 13px;
}

.countdown {
  font-weight: 700;
  font-size: 16px;
  color: var(--el-color-primary);
  font-variant-numeric: tabular-nums;
}

.countdown.urgent {
  color: var(--el-color-danger);
}

.score-tip {
  margin-top: 6px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 1.5;
}

.final-score {
  font-weight: 800;
  font-size: 20px;
}

.final-score.pass {
  color: var(--el-color-success);
}

.final-score.fail {
  color: var(--el-color-danger);
}

.card-footer {
  display: flex;
  justify-content: flex-end;
}
</style>
