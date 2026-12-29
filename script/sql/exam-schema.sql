-- ============================================================
-- 在线考试系统业务表（prd 参考实现）
-- 说明：统一库 ry-cloud，所有表带 tenant_id 与若依审计字段
-- 执行方式：mysql --default-character-set=utf8mb4 < script/sql/exam-schema.sql
-- ============================================================

USE `ry-cloud`;

CREATE TABLE IF NOT EXISTS exam_question (
  id bigint NOT NULL COMMENT '题目ID',
  tenant_id varchar(20) NOT NULL DEFAULT '000000' COMMENT '租户编号',
  question_type varchar(20) NOT NULL COMMENT '题型 SINGLE/MULTI/JUDGE',
  content varchar(1000) NOT NULL COMMENT '题干',
  option_a varchar(500) DEFAULT NULL COMMENT '选项A',
  option_b varchar(500) DEFAULT NULL COMMENT '选项B',
  option_c varchar(500) DEFAULT NULL COMMENT '选项C',
  option_d varchar(500) DEFAULT NULL COMMENT '选项D',
  correct_answer varchar(16) NOT NULL COMMENT '正确答案(选项字母，多选排序)',
  analysis varchar(1000) DEFAULT NULL COMMENT '答案解析',
  del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志(0正常 1删除)',
  create_dept bigint DEFAULT NULL COMMENT '创建部门',
  create_by bigint DEFAULT NULL COMMENT '创建者',
  create_time datetime DEFAULT NULL COMMENT '创建时间',
  update_by bigint DEFAULT NULL COMMENT '更新者',
  update_time datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_tenant_type (tenant_id, question_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='题库表';

CREATE TABLE IF NOT EXISTS exam_paper (
  id bigint NOT NULL COMMENT '试卷ID',
  tenant_id varchar(20) NOT NULL DEFAULT '000000' COMMENT '租户编号',
  title varchar(100) NOT NULL COMMENT '考试名称',
  description varchar(500) DEFAULT NULL COMMENT '考试说明',
  open_start_time datetime NOT NULL COMMENT '开放开始时间',
  open_end_time datetime NOT NULL COMMENT '开放结束时间',
  duration_minutes int NOT NULL COMMENT '答题时长(分钟)',
  compose_type varchar(20) NOT NULL COMMENT '组卷方式 MANUAL/RANDOM',
  total_score int NOT NULL DEFAULT 0 COMMENT '试卷总分',
  pass_score int NOT NULL DEFAULT 0 COMMENT '及格分',
  status varchar(20) NOT NULL DEFAULT 'DRAFT' COMMENT '状态 DRAFT/PUBLISHED/ENDED',
  publish_time datetime DEFAULT NULL COMMENT '发布时间',
  del_flag char(1) NOT NULL DEFAULT '0' COMMENT '删除标志(0正常 1删除)',
  create_dept bigint DEFAULT NULL COMMENT '创建部门',
  create_by bigint DEFAULT NULL COMMENT '创建者',
  create_time datetime DEFAULT NULL COMMENT '创建时间',
  update_by bigint DEFAULT NULL COMMENT '更新者',
  update_time datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_tenant_status (tenant_id, status),
  KEY idx_create_by (create_by)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷/考试表';

CREATE TABLE IF NOT EXISTS exam_paper_question (
  id bigint NOT NULL COMMENT '试卷题目ID',
  tenant_id varchar(20) NOT NULL DEFAULT '000000' COMMENT '租户编号',
  paper_id bigint NOT NULL COMMENT '试卷ID',
  question_id bigint NOT NULL COMMENT '题库题目ID',
  question_type varchar(20) NOT NULL COMMENT '题型快照',
  content varchar(1000) NOT NULL COMMENT '题干快照',
  option_a varchar(500) DEFAULT NULL COMMENT '选项A快照',
  option_b varchar(500) DEFAULT NULL COMMENT '选项B快照',
  option_c varchar(500) DEFAULT NULL COMMENT '选项C快照',
  option_d varchar(500) DEFAULT NULL COMMENT '选项D快照',
  correct_answer varchar(16) NOT NULL COMMENT '正确答案快照',
  analysis varchar(1000) DEFAULT NULL COMMENT '解析快照',
  score int NOT NULL DEFAULT 0 COMMENT '本题分值',
  sort_order int NOT NULL DEFAULT 0 COMMENT '题目顺序',
  create_dept bigint DEFAULT NULL COMMENT '创建部门',
  create_by bigint DEFAULT NULL COMMENT '创建者',
  create_time datetime DEFAULT NULL COMMENT '创建时间',
  update_by bigint DEFAULT NULL COMMENT '更新者',
  update_time datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  KEY idx_paper_sort (paper_id, sort_order),
  KEY idx_question (question_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='试卷题目表(含题目快照)';

CREATE TABLE IF NOT EXISTS exam_record (
  id bigint NOT NULL COMMENT '考试记录ID',
  tenant_id varchar(20) NOT NULL DEFAULT '000000' COMMENT '租户编号',
  paper_id bigint NOT NULL COMMENT '试卷ID',
  user_id bigint NOT NULL COMMENT '学生用户ID',
  status varchar(32) NOT NULL COMMENT '状态 IN_PROGRESS/RETAKE_AVAILABLE/RETAKE_IN_PROGRESS/PASSED/FAILED/ABSENT',
  current_attempt int NOT NULL DEFAULT 1 COMMENT '当前/最近作答轮次(1首考 2补考)',
  start_time datetime DEFAULT NULL COMMENT '当前轮次开始时间',
  deadline_time datetime DEFAULT NULL COMMENT '当前轮次答题截止时间',
  first_submit_time datetime DEFAULT NULL COMMENT '首次交卷时间',
  retake_deadline datetime DEFAULT NULL COMMENT '补考截止时间(首次交卷+180分钟)',
  first_score int DEFAULT NULL COMMENT '首考得分',
  retake_score int DEFAULT NULL COMMENT '补考得分',
  final_score int DEFAULT NULL COMMENT '最终成绩(缺考为0，待补考为空)',
  create_dept bigint DEFAULT NULL COMMENT '创建部门',
  create_by bigint DEFAULT NULL COMMENT '创建者',
  create_time datetime DEFAULT NULL COMMENT '创建时间',
  update_by bigint DEFAULT NULL COMMENT '更新者',
  update_time datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_record (tenant_id, paper_id, user_id),
  KEY idx_status_deadline (status, deadline_time),
  KEY idx_retake (status, retake_deadline)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='学生考试汇总记录';

CREATE TABLE IF NOT EXISTS exam_answer (
  id bigint NOT NULL COMMENT '作答ID',
  tenant_id varchar(20) NOT NULL DEFAULT '000000' COMMENT '租户编号',
  record_id bigint NOT NULL COMMENT '考试记录ID',
  paper_id bigint NOT NULL COMMENT '试卷ID',
  question_id bigint NOT NULL COMMENT '试卷题目ID(exam_paper_question.id)',
  attempt_no int NOT NULL COMMENT '轮次(1首考 2补考)',
  my_answer varchar(16) DEFAULT NULL COMMENT '学生答案(规范化字母串，未作答为空)',
  is_correct tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否正确',
  score int NOT NULL DEFAULT 0 COMMENT '本题得分',
  create_dept bigint DEFAULT NULL COMMENT '创建部门',
  create_by bigint DEFAULT NULL COMMENT '创建者',
  create_time datetime DEFAULT NULL COMMENT '创建时间',
  update_by bigint DEFAULT NULL COMMENT '更新者',
  update_time datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_answer (record_id, attempt_no, question_id),
  KEY idx_record_attempt (record_id, attempt_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='作答明细表';

CREATE TABLE IF NOT EXISTS exam_result_log (
  id bigint NOT NULL COMMENT '流水ID',
  tenant_id varchar(20) NOT NULL DEFAULT '000000' COMMENT '租户编号',
  record_id bigint NOT NULL COMMENT '考试记录ID',
  attempt_no int NOT NULL COMMENT '轮次(1首考 2补考)',
  paper_id bigint DEFAULT NULL COMMENT '试卷ID',
  user_id bigint DEFAULT NULL COMMENT '学生用户ID',
  score int DEFAULT NULL COMMENT '得分',
  passed tinyint(1) DEFAULT NULL COMMENT '是否及格',
  payload text COMMENT '原始消息JSON',
  create_dept bigint DEFAULT NULL COMMENT '创建部门',
  create_by bigint DEFAULT NULL COMMENT '创建者',
  create_time datetime DEFAULT NULL COMMENT '创建时间',
  update_by bigint DEFAULT NULL COMMENT '更新者',
  update_time datetime DEFAULT NULL COMMENT '更新时间',
  PRIMARY KEY (id),
  UNIQUE KEY uk_result_log (record_id, attempt_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='交卷结果消息消费流水表';
