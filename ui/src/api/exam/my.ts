import request from '@/utils/request';

// 我的考试列表
export function listMyExam() {
  return request({
    url: '/exam/my/list',
    method: 'get'
  });
}

// 开始/继续考试或补考
export function startExam(paperId: string | number) {
  return request({
    url: '/exam/my/start/' + paperId,
    method: 'post'
  });
}

// 获取答题卷面与已保存答案
export function getTakePaper(recordId: string | number) {
  return request({
    url: '/exam/my/take/' + recordId,
    method: 'get'
  });
}

// 保存单题答案
export function saveAnswer(data: { recordId: string | number; questionId: string | number; answer: string }) {
  return request({
    url: '/exam/my/answer',
    method: 'post',
    data
  });
}

// 交卷
export function submitExam(recordId: string | number) {
  return request({
    url: '/exam/my/submit/' + recordId,
    method: 'post'
  });
}

// 成绩与作答详情
export function getExamDetail(recordId: string | number) {
  return request({
    url: '/exam/my/detail/' + recordId,
    method: 'get'
  });
}
