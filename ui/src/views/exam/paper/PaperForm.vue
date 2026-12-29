<template>
  <el-dialog
    v-model="visible"
    :title="paperId ? '编辑考试（草稿）' : '新增考试'"
    width="1040px"
    top="5vh"
    append-to-body
    destroy-on-close
    :close-on-click-modal="false"
  >
    <div v-loading="initializing" class="paper-form-wrap">
      <el-form ref="formRef" :model="form" :rules="rules" label-width="96px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="考试名称" prop="title">
              <el-input v-model="form.title" maxlength="100" placeholder="请输入考试名称" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="答题时长" prop="durationMinutes">
              <el-input-number v-model="form.durationMinutes" :min="1" :max="600" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="6">
            <el-form-item label="及格分" prop="passScore">
              <el-input-number v-model="form.passScore" :min="1" :max="Math.max(totalScore, 1)" controls-position="right" style="width: 100%" />
            </el-form-item>
          </el-col>
        </el-row>
        <el-form-item label="考试说明">
          <el-input v-model="form.description" type="textarea" :rows="2" maxlength="500" show-word-limit placeholder="选填，展示在考试列表与答题页" />
        </el-form-item>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="开放开始" prop="openStartTime">
              <el-date-picker
                v-model="form.openStartTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                format="YYYY-MM-DD HH:mm:ss"
                placeholder="选择开放开始时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="开放结束" prop="openEndTime">
              <el-date-picker
                v-model="form.openEndTime"
                type="datetime"
                value-format="YYYY-MM-DD HH:mm:ss"
                format="YYYY-MM-DD HH:mm:ss"
                placeholder="选择开放结束时间"
                style="width: 100%"
              />
            </el-form-item>
          </el-col>
        </el-row>
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="组卷方式" prop="composeType">
              <el-radio-group v-model="form.composeType">
                <el-radio v-for="item in COMPOSE_TYPES" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <div class="score-summary">
              当前总分：<span>{{ totalScore }}</span> 分，及格分：<span>{{ form.passScore || 0 }}</span> 分
              <span class="summary-tip">（总分变化时自动按 60% 计算及格分，可手动修改）</span>
            </div>
          </el-col>
        </el-row>
      </el-form>

      <!-- 手动组卷 -->
      <template v-if="form.composeType === 'MANUAL'">
        <el-divider content-position="left">手动组卷</el-divider>
        <el-row :gutter="14">
          <el-col :span="13">
            <el-card shadow="never" class="compose-card">
              <template #header>
                <div class="compose-header">
                  <span class="compose-title">候选题目</span>
                  <el-button type="primary" size="small" :disabled="candidateSelection.length === 0" @click="addSelectedQuestions">
                    加入试卷（{{ candidateSelection.length }}）
                  </el-button>
                </div>
              </template>
              <el-form :model="optionQuery" :inline="true" size="small">
                <el-form-item label="题型">
                  <el-select v-model="optionQuery.questionType" placeholder="全部" clearable style="width: 100px" @change="searchCandidates">
                    <el-option v-for="item in QUESTION_TYPES" :key="item.value" :label="item.label" :value="item.value" />
                  </el-select>
                </el-form-item>
                <el-form-item label="题干">
                  <el-input v-model="optionQuery.content" placeholder="关键词" clearable style="width: 140px" @keyup.enter="searchCandidates" />
                </el-form-item>
                <el-form-item>
                  <el-button type="primary" icon="Search" @click="searchCandidates">查询</el-button>
                </el-form-item>
              </el-form>
              <el-table
                ref="candidateTableRef"
                v-loading="candidateLoading"
                row-key="id"
                border
                size="small"
                :data="candidates"
                max-height="300"
                @selection-change="handleCandidateSelectionChange"
              >
                <el-table-column type="selection" width="42" :reserve-selection="false" />
                <el-table-column label="题干" prop="content" min-width="180" show-overflow-tooltip />
                <el-table-column label="题型" width="70" align="center">
                  <template #default="scope">{{ questionTypeLabel(scope.row.questionType) }}</template>
                </el-table-column>
              </el-table>
              <div class="candidate-pager">
                <span>共 {{ candidateTotal }} 题</span>
                <el-pagination
                  v-model:current-page="optionQuery.pageNum"
                  v-model:page-size="optionQuery.pageSize"
                  small
                  layout="prev, pager, next"
                  :total="candidateTotal"
                  @current-change="loadCandidates"
                />
              </div>
            </el-card>
          </el-col>
          <el-col :span="11">
            <el-card shadow="never" class="compose-card">
              <template #header>
                <div class="compose-header">
                  <span class="compose-title">已选题目（{{ selectedQuestions.length }} 道 / {{ totalScore }} 分）</span>
                  <el-button type="danger" link :disabled="selectedQuestions.length === 0" @click="selectedQuestions = []">清空</el-button>
                </div>
              </template>
              <el-table border size="small" :data="selectedQuestions" max-height="360">
                <el-table-column type="index" label="#" width="46" align="center" />
                <el-table-column label="题干" prop="content" min-width="150" show-overflow-tooltip />
                <el-table-column label="题型" width="64" align="center">
                  <template #default="scope">{{ questionTypeLabel(scope.row.questionType) }}</template>
                </el-table-column>
                <el-table-column label="分值" width="96" align="center">
                  <template #default="scope">
                    <el-input-number v-model="scope.row.score" :min="1" :max="100" size="small" controls-position="right" style="width: 76px" />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="58" align="center">
                  <template #default="scope">
                    <el-button type="danger" link icon="Delete" @click="removeSelected(scope.$index)" />
                  </template>
                </el-table-column>
              </el-table>
            </el-card>
          </el-col>
        </el-row>
      </template>

      <!-- 随机组卷 -->
      <template v-else>
        <el-divider content-position="left">随机组卷</el-divider>
        <el-alert type="info" :closable="false" show-icon class="mb-3" title="保存/发布后会立刻按规则从题库随机抽题并写入试卷题目快照，之后题库修改不影响已抽快照。" />
        <el-table border :data="randomRules">
          <el-table-column label="题型" width="140" align="center">
            <template #default="scope">
              <el-tag>{{ questionTypeLabel(scope.row.questionType) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="抽取数量" align="center">
            <template #default="scope">
              <el-input-number v-model="scope.row.count" :min="0" :max="200" controls-position="right" />
            </template>
          </el-table-column>
          <el-table-column label="每题分值" align="center">
            <template #default="scope">
              <el-input-number v-model="scope.row.score" :min="1" :max="100" controls-position="right" />
            </template>
          </el-table-column>
          <el-table-column label="小计" width="120" align="center">
            <template #default="scope">{{ (Number(scope.row.count) || 0) * (Number(scope.row.score) || 0) }} 分</template>
          </el-table-column>
        </el-table>
        <div class="compose-hint">某一题型抽取数量填 0 表示不抽取；保存时若题库题量不足，后端会返回具体不足数量。</div>
      </template>
    </div>

    <template #footer>
      <el-button @click="visible = false">取 消</el-button>
      <el-button type="primary" :loading="submitting" @click="submitForm">保存草稿</el-button>
    </template>
  </el-dialog>
</template>

<script setup lang="ts">
import { nextTick, reactive, ref, watch, onMounted, getCurrentInstance, computed } from 'vue';
import { ElMessage } from 'element-plus';
import { getPaper, addPaper, updatePaper, listQuestionOptions } from '@/api/exam/paper';
import { COMPOSE_TYPES, QUESTION_TYPES, questionTypeLabel } from '../constants';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const props = defineProps<{
  modelValue: boolean;
  paperId?: string | number;
}>();

const emit = defineEmits<{
  (e: 'update:modelValue', value: boolean): void;
  (e: 'success'): void;
}>();

const visible = computed({
  get: () => props.modelValue,
  set: (value: boolean) => emit('update:modelValue', value)
});

interface SelectedQuestion {
  questionId: string | number;
  questionType: string;
  content: string;
  score: number;
}

interface RandomRuleRow {
  questionType: string;
  count: number;
  score: number;
}

const formRef = ref<ElFormInstance>();
const candidateTableRef = ref<any>();
const initializing = ref(false);
const submitting = ref(false);
const candidateLoading = ref(false);
const candidates = ref<any[]>([]);
const candidateTotal = ref(0);
const candidateSelection = ref<any[]>([]);
const selectedQuestions = ref<SelectedQuestion[]>([]);
const randomRules = ref<RandomRuleRow[]>([
  { questionType: 'SINGLE', count: 0, score: 5 },
  { questionType: 'MULTI', count: 0, score: 5 },
  { questionType: 'JUDGE', count: 0, score: 5 }
]);

const optionQuery = reactive({
  pageNum: 1,
  pageSize: 5,
  questionType: '',
  content: ''
});

const initForm = () => ({
  id: undefined as string | number | undefined,
  title: '',
  description: '',
  openStartTime: '',
  openEndTime: '',
  durationMinutes: 60,
  passScore: 0,
  composeType: 'MANUAL'
});

const form = reactive(initForm());

const rules = reactive({
  title: [{ required: true, message: '请输入考试名称', trigger: 'blur' }],
  durationMinutes: [{ required: true, message: '请输入答题时长', trigger: 'change' }],
  openStartTime: [{ required: true, message: '请选择开放开始时间', trigger: 'change' }],
  openEndTime: [{ required: true, message: '请选择开放结束时间', trigger: 'change' }],
  composeType: [{ required: true, message: '请选择组卷方式', trigger: 'change' }]
});

const totalScore = computed(() => {
  if (form.composeType === 'MANUAL') {
    return selectedQuestions.value.reduce((sum, item) => sum + (Number(item.score) || 0), 0);
  }
  return randomRules.value.reduce((sum, item) => sum + (Number(item.count) || 0) * (Number(item.score) || 0), 0);
});

// 总分变化时自动按 60% 计算及格分
watch(totalScore, (value) => {
  if (initializing.value) return;
  if (value > 0) {
    form.passScore = Math.round(value * 0.6);
  } else {
    form.passScore = 0;
  }
});

watch(
  () => form.composeType,
  (value) => {
    if (value === 'MANUAL' && candidates.value.length === 0) {
      loadCandidates();
    }
  }
);

const loadCandidates = async () => {
  candidateLoading.value = true;
  try {
    const res: any = await listQuestionOptions(optionQuery);
    candidates.value = res.rows || [];
    candidateTotal.value = res.total || 0;
  } finally {
    candidateLoading.value = false;
  }
};

const searchCandidates = () => {
  optionQuery.pageNum = 1;
  loadCandidates();
};

const handleCandidateSelectionChange = (rows: any[]) => {
  candidateSelection.value = rows;
};

const addSelectedQuestions = () => {
  for (const row of candidateSelection.value) {
    const exists = selectedQuestions.value.some((item) => String(item.questionId) === String(row.id));
    if (!exists) {
      selectedQuestions.value.push({
        questionId: row.id,
        questionType: row.questionType,
        content: row.content,
        score: 10
      });
    }
  }
  candidateTableRef.value?.clearSelection();
  candidateSelection.value = [];
};

const removeSelected = (index: number) => {
  selectedQuestions.value.splice(index, 1);
};

const resetForm = () => {
  Object.assign(form, initForm());
  selectedQuestions.value = [];
  randomRules.value = [
    { questionType: 'SINGLE', count: 0, score: 5 },
    { questionType: 'MULTI', count: 0, score: 5 },
    { questionType: 'JUDGE', count: 0, score: 5 }
  ];
  candidateSelection.value = [];
  optionQuery.pageNum = 1;
  optionQuery.questionType = '';
  optionQuery.content = '';
  formRef.value?.clearValidate();
};

const initDialog = async () => {
  initializing.value = true;
  resetForm();
  try {
    if (props.paperId) {
      const res: any = await getPaper(props.paperId);
      const detail = res.data || {};
      form.id = detail.id;
      form.title = detail.title || '';
      form.description = detail.description || '';
      form.openStartTime = detail.openStartTime || '';
      form.openEndTime = detail.openEndTime || '';
      form.durationMinutes = detail.durationMinutes || 60;
      form.passScore = detail.passScore || 0;
      form.composeType = detail.composeType || 'MANUAL';
      const questions = detail.questions || [];
      if (form.composeType === 'MANUAL') {
        selectedQuestions.value = questions.map((item: any) => ({
          questionId: item.questionId,
          questionType: item.questionType,
          content: item.content,
          score: item.score
        }));
      } else {
        // 随机组卷：从已抽题目快照反推各题型抽取数量与分值，编辑保存时会重新随机抽题
        randomRules.value = randomRules.value.map((rule) => {
          const sameType = questions.filter((item: any) => item.questionType === rule.questionType);
          return {
            ...rule,
            count: sameType.length,
            score: sameType.length > 0 ? sameType[0].score : rule.score
          };
        });
      }
      await nextTick();
      form.passScore = detail.passScore || 0;
    } else {
      await nextTick();
    }
  } finally {
    await nextTick();
    initializing.value = false;
    if (form.composeType === 'MANUAL') {
      loadCandidates();
    }
  }
};

watch(
  () => props.modelValue,
  (value) => {
    if (value) {
      initDialog();
    }
  }
);

onMounted(() => {
  if (props.modelValue) {
    initDialog();
  }
});

const compareDateTime = (a: string, b: string) => {
  return new Date(a.replace(/-/g, '/')).getTime() - new Date(b.replace(/-/g, '/')).getTime();
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    if (!form.openStartTime || !form.openEndTime || compareDateTime(form.openStartTime, form.openEndTime) >= 0) {
      proxy?.$modal.msgError('开放开始时间必须早于开放结束时间');
      return;
    }
    const payload: any = {
      id: form.id,
      title: form.title,
      description: form.description,
      openStartTime: form.openStartTime,
      openEndTime: form.openEndTime,
      durationMinutes: Number(form.durationMinutes),
      passScore: Number(form.passScore),
      composeType: form.composeType
    };
    if (form.composeType === 'MANUAL') {
      if (selectedQuestions.value.length === 0) {
        proxy?.$modal.msgError('手动组卷至少需要选择一道题目');
        return;
      }
      if (selectedQuestions.value.some((item) => !item.score || Number(item.score) <= 0)) {
        proxy?.$modal.msgError('每道题目的分值必须大于 0');
        return;
      }
      payload.questions = selectedQuestions.value.map((item) => ({
        questionId: item.questionId,
        score: Number(item.score)
      }));
      payload.randomRules = [];
    } else {
      const activeRules = randomRules.value.filter((item) => Number(item.count) > 0);
      if (activeRules.length === 0) {
        proxy?.$modal.msgError('随机组卷至少配置一种题型的抽取数量');
        return;
      }
      if (activeRules.some((item) => !item.score || Number(item.score) <= 0)) {
        proxy?.$modal.msgError('每题分值必须大于 0');
        return;
      }
      payload.randomRules = activeRules.map((item) => ({
        questionType: item.questionType,
        count: Number(item.count),
        score: Number(item.score)
      }));
      payload.questions = [];
    }
    if (!payload.passScore || payload.passScore <= 0 || payload.passScore > totalScore.value) {
      proxy?.$modal.msgError('及格分必须大于 0 且不能超过试卷总分');
      return;
    }
    submitting.value = true;
    try {
      if (form.id) {
        await updatePaper(payload);
      } else {
        await addPaper(payload);
      }
      ElMessage.success('保存成功');
      visible.value = false;
      emit('success');
    } finally {
      submitting.value = false;
    }
  });
};
</script>

<style scoped>
.paper-form-wrap {
  max-height: 72vh;
  overflow-y: auto;
  padding-right: 4px;
}

.score-summary {
  line-height: 32px;
  color: var(--el-text-color-regular);
  font-size: 13px;
}

.score-summary span {
  font-weight: 700;
  color: var(--el-color-primary);
}

.summary-tip {
  color: var(--el-text-color-secondary) !important;
  font-weight: 400 !important;
  font-size: 12px;
}

.compose-card {
  height: 100%;
}

.compose-card :deep(.el-card__body) {
  padding: 12px;
}

.compose-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.compose-title {
  font-weight: 600;
  font-size: 14px;
}

.candidate-pager {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.compose-hint {
  margin-top: 10px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.mb-3 {
  margin-bottom: 12px;
}
</style>
