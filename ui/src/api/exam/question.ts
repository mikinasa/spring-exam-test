import request from '@/utils/request';

export interface ExamQuestionQuery {
  pageNum?: number;
  pageSize?: number;
  questionType?: string;
  content?: string;
}

export interface ExamQuestionForm {
  id?: string | number;
  questionType: string;
  content: string;
  optionA?: string;
  optionB?: string;
  optionC?: string;
  optionD?: string;
  correctAnswer: string;
  analysis?: string;
}

// 分页查询题目
export function listQuestion(query?: ExamQuestionQuery) {
  return request({
    url: '/exam/question/list',
    method: 'get',
    params: query
  });
}

// 题目详情
export function getQuestion(id: string | number) {
  return request({
    url: '/exam/question/' + id,
    method: 'get'
  });
}

// 新增题目
export function addQuestion(data: ExamQuestionForm) {
  return request({
    url: '/exam/question',
    method: 'post',
    data
  });
}

// 编辑题目
export function updateQuestion(data: ExamQuestionForm) {
  return request({
    url: '/exam/question',
    method: 'put',
    data
  });
}

// 删除题目
export function delQuestion(ids: string | number | Array<string | number>) {
  return request({
    url: '/exam/question/' + ids,
    method: 'delete'
  });
}
