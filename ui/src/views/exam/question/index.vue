<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="题型">
          <el-select v-model="queryParams.questionType" placeholder="全部题型" clearable style="width: 160px">
            <el-option v-for="item in QUESTION_TYPES" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="题干关键词">
          <el-input
            v-model="queryParams.content"
            placeholder="请输入题干关键词"
            clearable
            style="width: 240px"
            @keyup.enter="handleQuery"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" @click="handleQuery">搜索</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="hover">
      <template #header>
        <el-row justify="space-between" align="middle">
          <el-button v-hasPermi="['exam:question:add']" type="primary" plain icon="Plus" @click="handleAdd">新增题目</el-button>
          <span class="exam-total">共 {{ total }} 道题目</span>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="questionList">
        <el-table-column label="题干" prop="content" min-width="260" show-overflow-tooltip />
        <el-table-column label="题型" width="90" align="center">
          <template #default="scope">
            <el-tag :type="scope.row.questionType === 'JUDGE' ? 'info' : scope.row.questionType === 'MULTI' ? 'warning' : ''">
              {{ questionTypeLabel(scope.row.questionType) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="正确答案" width="110" align="center">
          <template #default="scope">
            <span class="answer-text">{{ answerText(scope.row.correctAnswer) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="解析" prop="analysis" min-width="200" show-overflow-tooltip>
          <template #default="scope">{{ scope.row.analysis || '-' }}</template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" width="170" align="center">
          <template #default="scope">{{ scope.row.createTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template #default="scope">
            <el-button v-hasPermi="['exam:question:edit']" link type="primary" icon="Edit" @click="handleUpdate(scope.row)">
              修改
            </el-button>
            <el-button v-hasPermi="['exam:question:remove']" link type="danger" icon="Delete" @click="handleDelete(scope.row)">
              删除
            </el-button>
          </template>
        </el-table-column>
      </el-table>

      <pagination
        v-show="total > 0"
        v-model:page="queryParams.pageNum"
        v-model:limit="queryParams.pageSize"
        :total="total"
        @pagination="getList"
      />
    </el-card>

    <el-dialog v-model="dialogVisible" :title="form.id ? '编辑题目' : '新增题目'" width="700px" append-to-body destroy-on-close>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px">
        <el-form-item label="题型" prop="questionType">
          <el-radio-group v-model="form.questionType" @change="handleTypeChange">
            <el-radio v-for="item in QUESTION_TYPES" :key="item.value" :value="item.value">{{ item.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="题干" prop="content">
          <el-input v-model="form.content" type="textarea" :rows="3" maxlength="1000" show-word-limit placeholder="请输入题干内容" />
        </el-form-item>

        <template v-if="form.questionType === 'JUDGE'">
          <el-form-item label="选项">
            <div class="judge-options">
              <el-tag type="success">A. 是</el-tag>
              <el-tag type="danger">B. 否</el-tag>
            </div>
          </el-form-item>
          <el-form-item label="正确答案" prop="correctAnswer">
            <el-radio-group v-model="form.correctAnswer">
              <el-radio value="A">是（A）</el-radio>
              <el-radio value="B">否（B）</el-radio>
            </el-radio-group>
          </el-form-item>
        </template>

        <template v-else>
          <el-form-item v-for="option in optionFields" :key="option.key" :label="'选项' + option.key">
            <el-input v-model="form[option.field]" :placeholder="'请输入选项 ' + option.key + ' 的内容'" maxlength="500" />
          </el-form-item>
          <el-form-item label="正确答案" prop="correctAnswer">
            <el-radio-group v-if="form.questionType === 'SINGLE'" v-model="form.correctAnswer">
              <el-radio v-for="letter in letters" :key="letter" :value="letter">{{ letter }}</el-radio>
            </el-radio-group>
            <el-checkbox-group v-else v-model="multiAnswers">
              <el-checkbox v-for="letter in letters" :key="letter" :value="letter">{{ letter }}</el-checkbox>
            </el-checkbox-group>
            <div v-if="form.questionType === 'MULTI'" class="form-tip">多选题至少选择 2 个正确选项，提交时按字母顺序保存</div>
          </el-form-item>
        </template>

        <el-form-item label="解析">
          <el-input v-model="form.analysis" type="textarea" :rows="2" maxlength="1000" placeholder="选填，交卷后向学生展示" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取 消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitForm">确 定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup name="ExamQuestion" lang="ts">
import { listQuestion, getQuestion, addQuestion, updateQuestion, delQuestion } from '@/api/exam/question';
import { QUESTION_TYPES, answerText, questionTypeLabel } from '../constants';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;

const loading = ref(false);
const submitting = ref(false);
const total = ref(0);
const questionList = ref<any[]>([]);
const dialogVisible = ref(false);
const formRef = ref<ElFormInstance>();
const multiAnswers = ref<string[]>([]);
const letters = ['A', 'B', 'C', 'D'];
const optionFields = [
  { key: 'A', field: 'optionA' },
  { key: 'B', field: 'optionB' },
  { key: 'C', field: 'optionC' },
  { key: 'D', field: 'optionD' }
] as const;

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  questionType: '',
  content: ''
});

const initForm = () => ({
  id: undefined as string | number | undefined,
  questionType: 'SINGLE',
  content: '',
  optionA: '',
  optionB: '',
  optionC: '',
  optionD: '',
  correctAnswer: '',
  analysis: ''
});

const form = reactive(initForm());

const rules = reactive({
  questionType: [{ required: true, message: '请选择题型', trigger: 'change' }],
  content: [{ required: true, message: '请输入题干内容', trigger: 'blur' }],
  correctAnswer: [{ required: true, message: '请选择正确答案', trigger: 'change' }]
});

const getList = async () => {
  loading.value = true;
  try {
    const res: any = await listQuestion(queryParams);
    questionList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.questionType = '';
  queryParams.content = '';
  queryParams.pageNum = 1;
  getList();
};

const resetForm = () => {
  Object.assign(form, initForm());
  multiAnswers.value = [];
  formRef.value?.clearValidate();
};

const handleAdd = () => {
  resetForm();
  dialogVisible.value = true;
};

const handleUpdate = async (row: any) => {
  resetForm();
  const res: any = await getQuestion(row.id);
  const data = res.data || {};
  Object.assign(form, initForm(), data);
  if (form.questionType === 'MULTI') {
    multiAnswers.value = (form.correctAnswer || '').split('').filter(Boolean);
  }
  dialogVisible.value = true;
};

const handleTypeChange = () => {
  form.correctAnswer = '';
  form.optionA = '';
  form.optionB = '';
  form.optionC = '';
  form.optionD = '';
  multiAnswers.value = [];
  formRef.value?.clearValidate(['correctAnswer']);
};

const submitForm = () => {
  formRef.value?.validate(async (valid: boolean) => {
    if (!valid) return;
    if (form.questionType !== 'JUDGE') {
      for (const option of optionFields) {
        if (!String(form[option.field] || '').trim()) {
          proxy?.$modal.msgError(`选项 ${option.key} 不能为空`);
          return;
        }
      }
      if (form.questionType === 'MULTI') {
        if (multiAnswers.value.length < 2) {
          proxy?.$modal.msgError('多选题至少需要选择 2 个正确选项');
          return;
        }
        form.correctAnswer = [...multiAnswers.value].sort().join('');
      }
    }
    submitting.value = true;
    try {
      const payload: any = {
        id: form.id,
        questionType: form.questionType,
        content: form.content,
        correctAnswer: form.correctAnswer,
        analysis: form.analysis
      };
      if (form.questionType === 'JUDGE') {
        payload.optionA = '是';
        payload.optionB = '否';
      } else {
        payload.optionA = form.optionA;
        payload.optionB = form.optionB;
        payload.optionC = form.optionC;
        payload.optionD = form.optionD;
      }
      if (form.id) {
        await updateQuestion(payload);
      } else {
        await addQuestion(payload);
      }
      proxy?.$modal.msgSuccess('操作成功');
      dialogVisible.value = false;
      await getList();
    } finally {
      submitting.value = false;
    }
  });
};

const handleDelete = async (row: any) => {
  await proxy?.$modal.confirm(`是否确认删除该题目？`);
  await delQuestion(row.id);
  proxy?.$modal.msgSuccess('删除成功');
  if (questionList.value.length === 1 && queryParams.pageNum > 1) {
    queryParams.pageNum -= 1;
  }
  await getList();
};

onMounted(() => {
  getList();
});
</script>

<style scoped>
.exam-total {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.answer-text {
  font-weight: 600;
  color: var(--el-color-primary);
}

.judge-options {
  display: flex;
  gap: 12px;
}

.form-tip {
  width: 100%;
  margin-top: 4px;
  color: var(--el-text-color-secondary);
  font-size: 12px;
  line-height: 1.4;
}
</style>
