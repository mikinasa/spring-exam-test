<template>
  <div v-loading="loading" class="p-2 detail-page">
    <div class="detail-top">
      <el-button icon="ArrowLeft" @click="goBack">返回我的考试</el-button>
    </div>

    <template v-if="detail">
      <el-card shadow="hover" class="summary-card">
        <div class="summary-head">
          <div>
            <div class="detail-title">{{ detail.paperTitle }}</div>
            <div class="detail-sub">
              总分 {{ detail.totalScore }} 分 · 及格分 {{ detail.passScore }} 分
            </div>
          </div>
          <el-tag size="large" :type="displayStatusTag(detail.status)" effect="light">
            {{ displayStatusLabel(detail.status) }}
          </el-tag>
        </div>

        <el-row :gutter="12" class="score-grid">
          <el-col :xs="12" :sm="6">
            <div class="score-cell">
              <div class="score-label">首考成绩</div>
              <div class="score-value">{{ detail.firstScore ?? '-' }}</div>
            </div>
          </el-col>
          <el-col :xs="12" :sm="6">
            <div class="score-cell">
              <div class="score-label">补考成绩</div>
              <div class="score-value">{{ detail.retakeScore ?? '-' }}</div>
            </div>
          </el-col>
          <el-col :xs="12" :sm="6">
            <div class="score-cell highlight">
              <div class="score-label">最终成绩</div>
              <div class="score-value">{{ detail.finalScore ?? '-' }}</div>
            </div>
          </el-col>
          <el-col :xs="12" :sm="6">
            <div class="score-cell">
              <div class="score-label">首次交卷时间</div>
              <div class="score-time">{{ detail.firstSubmitTime || '-' }}</div>
            </div>
          </el-col>
        </el-row>

        <div v-if="detail.retakeDeadline && detail.status === 'RETAKE_AVAILABLE'" class="retake-tip">
          首考未及格，可在 <strong>{{ detail.retakeDeadline }}</strong> 前参加一次补考，补考成绩为最终成绩。
        </div>
        <div v-if="detail.status === 'ABSENT'" class="absent-tip">
          <template v-if="detail.firstScore !== null && detail.firstScore !== undefined">
            首考 {{ detail.firstScore }} 分，补考截止时间前未参加补考，判定缺考，最终成绩 0 分；以下保留首考作答明细。
          </template>
          <template v-else>未在开放时间内参加首次考试，判定缺考，最终成绩 0 分。</template>
        </div>
      </el-card>

      <el-card v-if="detail.attempts && detail.attempts.length > 0" shadow="hover" class="attempt-card">
        <template #header>
          <div class="attempt-header">
            <span class="attempt-title">作答明细</span>
            <el-radio-group v-if="detail.attempts.length > 1" v-model="activeAttempt" size="small">
              <el-radio-button v-for="attempt in detail.attempts" :key="attempt.attemptNo" :value="attempt.attemptNo">
                {{ attempt.attemptNo === 1 ? '首考' : '补考' }}（{{ attempt.score }} 分）
              </el-radio-button>
            </el-radio-group>
          </div>
        </template>

        <div v-if="currentAttempt" class="attempt-meta">
          <span>
            {{ currentAttempt.attemptNo === 1 ? '首考' : '补考' }}得分：
            <strong>{{ currentAttempt.score }}</strong> / {{ detail.totalScore }}
          </span>
          <span>交卷时间：{{ currentAttempt.submitTime || '-' }}</span>
          <el-tag :type="currentAttempt.passed ? 'success' : 'danger'" size="small">
            {{ currentAttempt.passed ? '本场及格' : '本场未及格' }}
          </el-tag>
        </div>

        <div v-if="currentAttempt" class="question-review-list">
          <div v-for="(item, index) in currentAttempt.questions" :key="item.questionId" class="review-item">
            <div class="review-head">
              <div class="review-title">
                <span class="review-index">第 {{ index + 1 }} 题</span>
                <el-tag size="small" :type="item.questionType === 'JUDGE' ? 'info' : item.questionType === 'MULTI' ? 'warning' : ''">
                  {{ questionTypeLabel(item.questionType) }}
                </el-tag>
                <el-tag size="small" :type="item.isCorrect ? 'success' : item.myAnswer ? 'danger' : 'info'">
                  {{ item.isCorrect ? '回答正确' : item.myAnswer ? '回答错误' : '未作答' }}
                </el-tag>
              </div>
              <span class="review-score">得分 {{ item.gotScore }} / {{ item.score }}</span>
            </div>

            <div class="review-content">{{ item.content }}</div>

            <div class="review-options">
              <div
                v-for="option in item.options"
                :key="option.key"
                class="review-option"
                :class="optionClass(item, option.key)"
              >
                <span class="option-key">{{ option.key }}</span>
                <span class="option-label">{{ option.label }}</span>
                <span class="option-flags">
                  <el-tag v-if="isCorrectKey(item, option.key)" size="small" type="success" effect="plain">正确答案</el-tag>
                  <el-tag v-if="isMyKey(item, option.key) && !isCorrectKey(item, option.key)" size="small" type="danger" effect="plain">
                    我的答案
                  </el-tag>
                  <el-tag v-if="isMyKey(item, option.key) && isCorrectKey(item, option.key)" size="small" type="success" effect="plain">
                    我的答案
                  </el-tag>
                </span>
              </div>
            </div>

            <div class="answer-summary">
              <span>我的答案：{{ answerText(item.myAnswer) }}</span>
              <span>正确答案：{{ answerText(item.correctAnswer) }}</span>
            </div>

            <div v-if="item.analysis" class="analysis-box">
              <span class="analysis-label">解析</span>
              <span class="analysis-text">{{ item.analysis }}</span>
            </div>
          </div>
        </div>
      </el-card>

      <el-card v-else shadow="hover">
        <el-empty :description="detail.status === 'ABSENT' ? '本次考试缺考，无作答记录' : '暂无作答记录'" />
      </el-card>
    </template>

    <el-empty v-else-if="!loading" description="未找到成绩记录">
      <el-button type="primary" @click="goBack">返回我的考试</el-button>
    </el-empty>
  </div>
</template>

<script setup name="ExamDetail" lang="ts">
import { useRoute, useRouter } from 'vue-router';
import { getExamDetail } from '@/api/exam/my';
import { answerText, displayStatusLabel, displayStatusTag, questionTypeLabel } from '../../constants';

const route = useRoute();
const router = useRouter();

const loading = ref(true);
const detail = ref<any>(null);
const activeAttempt = ref<number>(1);

const currentAttempt = computed(() => {
  if (!detail.value || !detail.value.attempts) return null;
  return detail.value.attempts.find((item: any) => item.attemptNo === activeAttempt.value) || detail.value.attempts[0] || null;
});

const hasLetter = (letters: string | undefined, key: string) => {
  return Boolean(letters && letters.includes(key));
};

const isCorrectKey = (item: any, key: string) => hasLetter(item.correctAnswer, key);
const isMyKey = (item: any, key: string) => hasLetter(item.myAnswer, key);

const optionClass = (item: any, key: string) => {
  const correct = isCorrectKey(item, key);
  const mine = isMyKey(item, key);
  return {
    'is-correct': correct,
    'is-wrong': mine && !correct,
    'is-mine-correct': mine && correct
  };
};

const goBack = () => {
  router.replace('/exam/my');
};

const loadDetail = async () => {
  const recordId = String(route.query.recordId || '');
  if (!recordId) {
    loading.value = false;
    return;
  }
  loading.value = true;
  try {
    const res: any = await getExamDetail(recordId);
    detail.value = res.data || null;
    if (detail.value && detail.value.attempts && detail.value.attempts.length > 0) {
      activeAttempt.value = detail.value.attempts[0].attemptNo;
    }
  } catch (e) {
    detail.value = null;
  } finally {
    loading.value = false;
  }
};

onMounted(() => {
  loadDetail();
});
</script>

<style scoped>
.detail-page {
  max-width: 1080px;
  margin: 0 auto;
}

.detail-top {
  margin-bottom: 12px;
}

.summary-card {
  margin-bottom: 16px;
}

.summary-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 16px;
}

.detail-title {
  font-weight: 700;
  font-size: 20px;
  color: var(--el-text-color-primary);
}

.detail-sub {
  margin-top: 6px;
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.score-grid {
  margin-bottom: 4px;
}

.score-cell {
  padding: 12px;
  border-radius: 6px;
  background: var(--el-fill-color-light);
  text-align: center;
}

.score-cell.highlight {
  background: var(--el-color-primary-light-9);
}

.score-label {
  margin-bottom: 4px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.score-value {
  font-weight: 800;
  font-size: 22px;
  color: var(--el-text-color-primary);
}

.score-cell.highlight .score-value {
  color: var(--el-color-primary);
}

.score-time {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.5;
  color: var(--el-text-color-regular);
  word-break: break-all;
}

.retake-tip,
.absent-tip {
  margin-top: 12px;
  padding: 10px 12px;
  border-radius: 6px;
  font-size: 13px;
  line-height: 1.6;
}

.retake-tip {
  background: var(--el-color-warning-light-9);
  color: var(--el-color-warning-dark-2);
}

.absent-tip {
  background: var(--el-color-info-light-9);
  color: var(--el-text-color-regular);
}

.attempt-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  flex-wrap: wrap;
}

.attempt-title {
  font-weight: 700;
  font-size: 15px;
}

.attempt-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 18px;
  margin-bottom: 14px;
  color: var(--el-text-color-regular);
  font-size: 13px;
}

.question-review-list {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.review-item {
  padding: 14px 16px;
  border: 1px solid var(--el-border-color-light);
  border-radius: 8px;
}

.review-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 8px;
}

.review-title {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
}

.review-index {
  font-weight: 700;
}

.review-score {
  flex-shrink: 0;
  font-weight: 600;
  color: var(--el-color-primary);
}

.review-content {
  margin-bottom: 10px;
  line-height: 1.7;
  white-space: pre-wrap;
  color: var(--el-text-color-primary);
}

.review-options {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.review-option {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  padding: 7px 10px;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 6px;
  font-size: 13px;
  line-height: 1.5;
}

.review-option.is-correct,
.review-option.is-mine-correct {
  border-color: var(--el-color-success-light-5);
  background: var(--el-color-success-light-9);
}

.review-option.is-wrong {
  border-color: var(--el-color-danger-light-5);
  background: var(--el-color-danger-light-9);
}

.option-key {
  flex-shrink: 0;
  font-weight: 700;
}

.option-label {
  flex: 1;
  word-break: break-word;
}

.option-flags {
  display: flex;
  flex-shrink: 0;
  gap: 4px;
}

.answer-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 20px;
  margin-top: 10px;
  color: var(--el-text-color-regular);
  font-size: 13px;
}

.analysis-box {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  padding: 9px 12px;
  border-radius: 6px;
  background: var(--el-fill-color-light);
  font-size: 13px;
  line-height: 1.6;
}

.analysis-label {
  flex-shrink: 0;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.analysis-text {
  color: var(--el-text-color-regular);
}
</style>
