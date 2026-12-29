<template>
  <div class="p-2">
    <el-card shadow="hover" class="mb-[10px]">
      <el-form :model="queryParams" :inline="true">
        <el-form-item label="考试名称">
          <el-input v-model="queryParams.title" placeholder="请输入考试名称" clearable style="width: 220px" @keyup.enter="handleQuery" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryParams.status" placeholder="全部状态" clearable style="width: 150px">
            <el-option v-for="item in PAPER_STATUS" :key="item.value" :label="item.label" :value="item.value" />
          </el-select>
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
          <el-button v-hasPermi="['exam:paper:add']" type="primary" plain icon="Plus" @click="handleAdd">新增考试</el-button>
          <span class="exam-total">共 {{ total }} 场考试</span>
        </el-row>
      </template>

      <el-table v-loading="loading" border :data="paperList">
        <el-table-column label="考试名称" prop="title" min-width="200" show-overflow-tooltip />
        <el-table-column label="开放时间" width="230" align="center">
          <template #default="scope">
            <div class="time-line">{{ scope.row.openStartTime || '-' }}</div>
            <div class="time-line">至 {{ scope.row.openEndTime || '-' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="答题时长" width="96" align="center">
          <template #default="scope">{{ scope.row.durationMinutes }} 分钟</template>
        </el-table-column>
        <el-table-column label="组卷方式" width="100" align="center">
          <template #default="scope">{{ composeTypeLabel(scope.row.composeType) }}</template>
        </el-table-column>
        <el-table-column label="总分 / 及格分" width="120" align="center">
          <template #default="scope">
            <span class="score-text">{{ scope.row.totalScore }} / {{ scope.row.passScore }}</span>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="90" align="center">
          <template #default="scope">
            <el-tag :type="paperStatusTag(scope.row.status)">{{ paperStatusLabel(scope.row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" prop="createTime" width="170" align="center">
          <template #default="scope">{{ scope.row.createTime || '-' }}</template>
        </el-table-column>
        <el-table-column label="操作" width="290" align="center" fixed="right">
          <template #default="scope">
            <el-button
              v-hasPermi="['exam:paper:edit']"
              link
              type="primary"
              icon="Edit"
              :disabled="scope.row.status !== 'DRAFT'"
              @click="handleEdit(scope.row)"
            >
              编辑
            </el-button>
            <el-button
              v-hasPermi="['exam:paper:publish']"
              link
              type="success"
              icon="Promotion"
              :disabled="scope.row.status !== 'DRAFT'"
              @click="handlePublish(scope.row)"
            >
              发布
            </el-button>
            <el-button v-hasPermi="['exam:result:list']" link type="warning" icon="DataAnalysis" @click="goScore(scope.row)">
              成绩
            </el-button>
            <el-button
              v-hasPermi="['exam:paper:remove']"
              link
              type="danger"
              icon="Delete"
              :disabled="scope.row.status !== 'DRAFT'"
              @click="handleDelete(scope.row)"
            >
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

    <PaperForm v-model="formVisible" :paper-id="currentPaperId" @success="getList" />
  </div>
</template>

<script setup name="ExamPaper" lang="ts">
import { useRouter } from 'vue-router';
import { listPaper, delPaper, publishPaper } from '@/api/exam/paper';
import { PAPER_STATUS, paperStatusLabel, composeTypeLabel } from '../constants';
import PaperForm from './PaperForm.vue';

const { proxy } = getCurrentInstance() as ComponentInternalInstance;
const router = useRouter();

const loading = ref(false);
const total = ref(0);
const paperList = ref<any[]>([]);
const formVisible = ref(false);
const currentPaperId = ref<string | number | undefined>(undefined);

const queryParams = reactive({
  pageNum: 1,
  pageSize: 10,
  title: '',
  status: ''
});

const paperStatusTag = (status?: string) => {
  return PAPER_STATUS.find((item) => item.value === status)?.tagType || 'info';
};

const getList = async () => {
  loading.value = true;
  try {
    const res: any = await listPaper(queryParams);
    paperList.value = res.rows || [];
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
  queryParams.title = '';
  queryParams.status = '';
  queryParams.pageNum = 1;
  getList();
};

const handleAdd = () => {
  currentPaperId.value = undefined;
  formVisible.value = true;
};

const handleEdit = (row: any) => {
  if (row.status !== 'DRAFT') return;
  currentPaperId.value = row.id;
  formVisible.value = true;
};

const handlePublish = async (row: any) => {
  await proxy?.$modal.confirm(`确认发布考试「${row.title}」吗？发布后学生即可在开放时间内参加。`);
  await publishPaper(row.id);
  proxy?.$modal.msgSuccess('发布成功');
  await getList();
};

const handleDelete = async (row: any) => {
  await proxy?.$modal.confirm(`确认删除草稿考试「${row.title}」吗？`);
  await delPaper(row.id);
  proxy?.$modal.msgSuccess('删除成功');
  if (paperList.value.length === 1 && queryParams.pageNum > 1) {
    queryParams.pageNum -= 1;
  }
  await getList();
};

const goScore = (row: any) => {
  router.push({ path: '/exam/score', query: { paperId: row.id } });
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

.time-line {
  line-height: 20px;
  font-size: 12px;
}

.score-text {
  font-weight: 600;
  color: var(--el-color-primary);
}
</style>
