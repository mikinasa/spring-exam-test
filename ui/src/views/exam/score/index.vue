<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="选择考试">
          <el-select
            v-model="queryParams.paperId"
            placeholder="请选择我创建的考试"
            filterable
            clearable
            style="width: 320px"
            @change="handlePaperChange"
          >
            <el-option v-for="item in paperOptions" :key="item.id" :label="item.title + '（' + paperStatusLabel(item.status) + '）'" :value="item.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 150px" @change="handleQuery">
            <el-option v-for="item in DISPLAY_STATUS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" icon="Search" :disabled="!queryParams.paperId" @click="handleQuery">查询</el-button>
          <el-button icon="Refresh" @click="resetQuery">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="hover">
      <template #header>
        <el-row justify="space-between" align="middle">
          <span class="card-title">
            学生成绩
            <span v-if="currentPaperTitle" class="paper-name">· {{ currentPaperTitle }}</span>
          </span>
          <span class="exam-total">共 {{ total }} 条记录</span>
        </el-row>
      </template>

      <el-empty v-if="!queryParams.paperId" description="请先选择一场考试查看学生成绩" />
      <template v-else>
        <el-table v-loading="loading" border :data="scoreList">
          <el-table-column label="学生账号" prop="username" min-width="110" align="center">
            <template #default="scope">{{ scope.row.username || '-' }}</template>
          </el-table-column>
          <el-table-column label="姓名" prop="nickname" min-width="110" align="center">
            <template #default="scope">{{ scope.row.nickname || '-' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="100" align="center">
            <template #default="scope">
              <el-tag :type="displayStatusTag(scope.row.status)">{{ displayStatusLabel(scope.row.status) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="首考成绩" width="100" align="center">
            <template #default="scope">
              <span :class="scoreClass(scope.row, 'first')">{{ scope.row.firstScore ?? '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="补考成绩" width="100" align="center">
            <template #default="scope">
              <span>{{ scope.row.retakeScore ?? '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="最终成绩" width="100" align="center">
            <template #default="scope">
              <span class="final-score">{{ scope.row.finalScore ?? '-' }}</span>
            </template>
          </el-table-column>
          <el-table-column label="首次交卷时间" width="168" align="center">
            <template #default="scope">{{ scope.row.firstSubmitTime || '-' }}</template>
          </el-table-column>
          <el-table-column label="补考截止时间" width="168" align="center">
            <template #default="scope">{{ scope.row.retakeDeadline || '-' }}</template>
          </el-table-column>
          <el-table-column label="补考交卷时间" width="168" align="center">
            <template #default="scope">{{ scope.row.retakeSubmitTime || '-' }}</template>
          </el-table-column>
        </el-table>

        <pagination
          v-show="total > 0"
          v-model:page="queryParams.pageNum"
          v-model:limit="queryParams.pageSize"
          :total="total"
          @pagination="getList"
        />
      </template>
    </el-card>
  </div>
</template>

<script setup name="ExamScore" lang="ts">
import { useRoute } from 'vue-router';
import { listPaper, listScore } from '@/api/exam/paper';
import { DISPLAY_STATUS, displayStatusLabel, displayStatusTag, paperStatusLabel } from '../constants';

const route = useRoute();

const loading = ref(false);
const total = ref(0);
const scoreList = ref<any[]>([]);
const paperOptions = ref<any[]>([]);
const currentPaperTitle = ref('');

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  paperId: (route.query.paperId as string) || '',
  status: ''
});

const loadPapers = async () => {
  const res: any = await listPaper({ pageNum: 1, pageSize: 100 });
  paperOptions.value = res.rows || [];
  if (queryParams.paperId) {
    currentPaperTitle.value = paperOptions.value.find((item) => String(item.id) === String(queryParams.paperId))?.title || '';
  }
};

const getList = async () => {
  if (!queryParams.paperId) {
    scoreList.value = [];
    total.value = 0;
    return;
  }
  loading.value = true;
  try {
    const res: any = await listScore(queryParams);
    scoreList.value = res.rows || [];
    total.value = res.total || 0;
  } finally {
    loading.value = false;
  }
};

const handlePaperChange = () => {
  currentPaperTitle.value = paperOptions.value.find((item) => String(item.id) === String(queryParams.paperId))?.title || '';
  queryParams.pageNum = 1;
  getList();
};

const handleQuery = () => {
  queryParams.pageNum = 1;
  getList();
};

const resetQuery = () => {
  queryParams.paperId = '';
  queryParams.status = '';
  currentPaperTitle.value = '';
  queryParams.pageNum = 1;
  scoreList.value = [];
  total.value = 0;
};

const scoreClass = (row: any, type: 'first') => {
  if (type === 'first' && row.status === 'RETAKE_AVAILABLE') return 'warning-score';
  return '';
};

onMounted(async () => {
  await loadPapers();
  if (queryParams.paperId) {
    await getList();
  }
});
</script>

<style scoped>
.card-title {
  font-weight: 600;
  font-size: 14px;
}

.paper-name {
  font-weight: 400;
  color: var(--el-text-color-secondary);
}

.exam-total {
  color: var(--el-text-color-secondary);
  font-size: 13px;
}

.final-score {
  font-weight: 700;
  color: var(--el-color-primary);
}

.warning-score {
  color: var(--el-color-warning);
  font-weight: 600;
}
</style>
