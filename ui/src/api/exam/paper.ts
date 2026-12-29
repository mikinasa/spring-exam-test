import request from '@/utils/request';

export interface PaperQuestionItem {
  questionId: string | number;
  score: number;
}

export interface RandomRule {
  questionType: string;
  count: number;
  score: number;
}

export interface PaperForm {
  id?: string | number;
  title: string;
  description?: string;
  openStartTime?: string;
  openEndTime?: string;
  durationMinutes?: number;
  passScore?: number;
  composeType: string;
  questions?: PaperQuestionItem[];
  randomRules?: RandomRule[];
}

// 教师自己的考试分页列表
export function listPaper(query?: any) {
  return request({
    url: '/exam/paper/list',
    method: 'get',
    params: query
  });
}

// 试卷详情（含题目快照）
export function getPaper(id: string | number) {
  return request({
    url: '/exam/paper/' + id,
    method: 'get'
  });
}

// 新增考试（保存草稿）
export function addPaper(data: PaperForm) {
  return request({
    url: '/exam/paper',
    method: 'post',
    data
  });
}

// 编辑考试（保存草稿）
export function updatePaper(data: PaperForm) {
  return request({
    url: '/exam/paper',
    method: 'put',
    data
  });
}

// 删除草稿
export function delPaper(ids: string | number | Array<string | number>) {
  return request({
    url: '/exam/paper/' + ids,
    method: 'delete'
  });
}

// 发布考试
export function publishPaper(id: string | number) {
  return request({
    url: '/exam/paper/publish/' + id,
    method: 'put'
  });
}

// 组卷候选题目查询
export function listQuestionOptions(query?: any) {
  return request({
    url: '/exam/paper/question/options',
    method: 'get',
    params: query
  });
}

// 教师成绩查询
export function listScore(query?: any) {
  return request({
    url: '/exam/result/list',
    method: 'get',
    params: query
  });
}
