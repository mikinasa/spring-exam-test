-- ============================================================
-- 在线考试系统演示数据（prd 分支，仅用于展示）
-- 说明：
--   1. 题库：6 道单选、4 道多选、4 道判断
--   2. 试卷：2001 进行中（Java 基础阶段测试）、2002 草稿、2003 已结束
--   3. 考试记录：student02 在 2001 待补考；student01 在 2003 已通过；student02 在 2003 补考缺考
--   4. 使用 INSERT IGNORE，可重复执行不覆盖已有数据；重新初始化演示数据请使用 --reset 或手动清表
-- ============================================================

USE `ry-cloud`;

-- ------------------------------------------------------------
-- 1. 题库
-- ------------------------------------------------------------
INSERT IGNORE INTO exam_question
(id, tenant_id, question_type, content, option_a, option_b, option_c, option_d, correct_answer, analysis, del_flag, create_dept, create_by, create_time, update_by, update_time)
VALUES
(1001, '000000', 'SINGLE', '以下哪个是 Java 的基本数据类型？', 'String', 'int', 'Integer', 'Object', 'B', 'int 是基本数据类型，String、Integer、Object 都是引用类型。', '0', 103, 100, NOW(), NULL, NULL),
(1002, '000000', 'SINGLE', '以下哪个类创建的字符串对象是不可变的？', 'String', 'StringBuilder', 'StringBuffer', 'ArrayList', 'A', 'String 对象不可变，每次拼接都会产生新对象。', '0', 103, 100, NOW(), NULL, NULL),
(1003, '000000', 'SINGLE', '比较两个 String 对象的内容是否相同，应该使用哪个方法？', '==', 'equals', 'hashCode', 'length', 'B', '== 比较引用地址，equals 比较字符串内容。', '0', 103, 100, NOW(), NULL, NULL),
(1004, '000000', 'SINGLE', 'Java 中类继承使用哪个关键字？', 'extends', 'implements', 'final', 'static', 'A', 'extends 用于类继承，implements 用于实现接口。', '0', 103, 100, NOW(), NULL, NULL),
(1005, '000000', 'SINGLE', '接口中抽象方法的默认修饰符是？', 'public abstract', 'private', 'protected', 'static', 'A', '接口中的抽象方法默认是 public abstract。', '0', 103, 100, NOW(), NULL, NULL),
(1006, '000000', 'SINGLE', '下列哪个集合类是线程安全的？', 'ArrayList', 'HashMap', 'HashSet', 'ConcurrentHashMap', 'D', 'ConcurrentHashMap 是线程安全的 Map 实现。', '0', 103, 100, NOW(), NULL, NULL),
(1011, '000000', 'MULTI', '下列属于 Java 基本数据类型的有？', 'int', 'String', 'boolean', 'double', 'ACD', 'String 是引用类型，int、boolean、double 是基本类型。', '0', 103, 100, NOW(), NULL, NULL),
(1012, '000000', 'MULTI', '关于 String 说法正确的有？', '对象不可变', '可以使用 + 拼接', '是基本数据类型', '有 length() 方法', 'ABD', 'String 是引用类型、不可变，可用 + 拼接并提供 length() 方法。', '0', 103, 100, NOW(), NULL, NULL),
(1013, '000000', 'MULTI', '下列属于 List 实现类的有？', 'ArrayList', 'LinkedList', 'HashSet', 'Vector', 'ABD', 'HashSet 实现 Set 接口，不是 List。', '0', 103, 100, NOW(), NULL, NULL),
(1014, '000000', 'MULTI', '面向对象的三大特性包括？', '封装', '继承', '多态', '编译', 'ABC', '封装、继承、多态是面向对象三大特性。', '0', 103, 100, NOW(), NULL, NULL),
(1021, '000000', 'JUDGE', 'Java 中一个类可以同时继承多个类。', '是', '否', NULL, NULL, 'B', 'Java 类只支持单继承，接口可以多实现。', '0', 103, 100, NOW(), NULL, NULL),
(1022, '000000', 'JUDGE', 'int 是 Java 的基本数据类型。', '是', '否', NULL, NULL, 'A', 'int 属于基本数据类型。', '0', 103, 100, NOW(), NULL, NULL),
(1023, '000000', 'JUDGE', 'String 是 Java 的基本数据类型。', '是', '否', NULL, NULL, 'B', 'String 是引用类型，不是基本数据类型。', '0', 103, 100, NOW(), NULL, NULL),
(1024, '000000', 'JUDGE', '构造方法可以被重写（Override）。', '是', '否', NULL, NULL, 'B', '构造方法不能被继承，也不能被重写。', '0', 103, 100, NOW(), NULL, NULL);

-- ------------------------------------------------------------
-- 2. 试卷
-- ------------------------------------------------------------
INSERT IGNORE INTO exam_paper
(id, tenant_id, title, description, open_start_time, open_end_time, duration_minutes, compose_type, total_score, pass_score, status, publish_time, del_flag, create_dept, create_by, create_time, update_by, update_time)
VALUES
(2001, '000000', 'Java 基础阶段测试', '覆盖 Java 基础语法、面向对象与集合的入门测试，请独立完成。',
 DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_ADD(NOW(), INTERVAL 30 DAY), 60, 'MANUAL', 100, 60, 'PUBLISHED', NOW(), '0', 103, 101, DATE_SUB(NOW(), INTERVAL 1 DAY), NULL, NULL),
(2002, '000000', 'Java 面向对象与集合专项练习（草稿）', '教师端草稿示例：可编辑组卷并发布。',
 DATE_ADD(NOW(), INTERVAL 2 DAY), DATE_ADD(NOW(), INTERVAL 5 DAY), 45, 'MANUAL', 50, 30, 'DRAFT', NULL, '0', 103, 101, NOW(), NULL, NULL),
(2003, '000000', 'Java 基础阶段测验（已结束）', '历史测验示例：包含已通过、补考缺考等成绩记录。',
 DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_SUB(NOW(), INTERVAL 4 DAY), 30, 'MANUAL', 100, 60, 'ENDED', DATE_SUB(NOW(), INTERVAL 6 DAY), '0', 103, 101, DATE_SUB(NOW(), INTERVAL 6 DAY), NULL, NULL);

-- ------------------------------------------------------------
-- 3. 试卷题目快照（从题库复制，保证演示数据与题库一致）
-- ------------------------------------------------------------
-- 试卷 2001：10 题 × 10 分 = 100 分
INSERT IGNORE INTO exam_paper_question
(id, tenant_id, paper_id, question_id, question_type, content, option_a, option_b, option_c, option_d, correct_answer, analysis, score, sort_order, create_dept, create_by, create_time, update_by, update_time)
SELECT m.paper_question_id, '000000', m.paper_id, q.id, q.question_type, q.content,
       q.option_a, q.option_b, q.option_c, q.option_d, q.correct_answer, q.analysis,
       m.score, m.sort_order, 103, 101, NOW(), NULL, NULL
FROM (
  SELECT 3001 AS paper_question_id, 2001 AS paper_id, 1001 AS qid, 10 AS score, 1 AS sort_order
  UNION ALL SELECT 3002, 2001, 1002, 10, 2
  UNION ALL SELECT 3003, 2001, 1003, 10, 3
  UNION ALL SELECT 3004, 2001, 1004, 10, 4
  UNION ALL SELECT 3005, 2001, 1005, 10, 5
  UNION ALL SELECT 3006, 2001, 1011, 10, 6
  UNION ALL SELECT 3007, 2001, 1012, 10, 7
  UNION ALL SELECT 3008, 2001, 1013, 10, 8
  UNION ALL SELECT 3009, 2001, 1021, 10, 9
  UNION ALL SELECT 3010, 2001, 1022, 10, 10
) m
JOIN exam_question q ON q.id = m.qid;

-- 试卷 2002（草稿）：5 题 × 10 分 = 50 分
INSERT IGNORE INTO exam_paper_question
(id, tenant_id, paper_id, question_id, question_type, content, option_a, option_b, option_c, option_d, correct_answer, analysis, score, sort_order, create_dept, create_by, create_time, update_by, update_time)
SELECT m.paper_question_id, '000000', m.paper_id, q.id, q.question_type, q.content,
       q.option_a, q.option_b, q.option_c, q.option_d, q.correct_answer, q.analysis,
       m.score, m.sort_order, 103, 101, NOW(), NULL, NULL
FROM (
  SELECT 3101 AS paper_question_id, 2002 AS paper_id, 1006 AS qid, 10 AS score, 1 AS sort_order
  UNION ALL SELECT 3102, 2002, 1011, 10, 2
  UNION ALL SELECT 3103, 2002, 1014, 10, 3
  UNION ALL SELECT 3104, 2002, 1023, 10, 4
  UNION ALL SELECT 3105, 2002, 1024, 10, 5
) m
JOIN exam_question q ON q.id = m.qid;

-- 试卷 2003（已结束）：10 题 × 10 分 = 100 分
INSERT IGNORE INTO exam_paper_question
(id, tenant_id, paper_id, question_id, question_type, content, option_a, option_b, option_c, option_d, correct_answer, analysis, score, sort_order, create_dept, create_by, create_time, update_by, update_time)
SELECT m.paper_question_id, '000000', m.paper_id, q.id, q.question_type, q.content,
       q.option_a, q.option_b, q.option_c, q.option_d, q.correct_answer, q.analysis,
       m.score, m.sort_order, 103, 101, DATE_SUB(NOW(), INTERVAL 6 DAY), NULL, NULL
FROM (
  SELECT 3201 AS paper_question_id, 2003 AS paper_id, 1001 AS qid, 10 AS score, 1 AS sort_order
  UNION ALL SELECT 3202, 2003, 1002, 10, 2
  UNION ALL SELECT 3203, 2003, 1003, 10, 3
  UNION ALL SELECT 3204, 2003, 1004, 10, 4
  UNION ALL SELECT 3205, 2003, 1005, 10, 5
  UNION ALL SELECT 3206, 2003, 1011, 10, 6
  UNION ALL SELECT 3207, 2003, 1012, 10, 7
  UNION ALL SELECT 3208, 2003, 1013, 10, 8
  UNION ALL SELECT 3209, 2003, 1021, 10, 9
  UNION ALL SELECT 3210, 2003, 1022, 10, 10
) m
JOIN exam_question q ON q.id = m.qid;

-- ------------------------------------------------------------
-- 4. 考试记录
-- 4001: student02(id=103) 在 2001 首考 50 分，待补考（补考截止 = 首次交卷 + 180 分钟）
-- 4002: student01(id=102) 在 2003 首考 80 分，已通过
-- 4003: student02(id=103) 在 2003 首考 50 分，补考超时缺考，最终 0 分
-- ------------------------------------------------------------
INSERT IGNORE INTO exam_record
(id, tenant_id, paper_id, user_id, status, current_attempt, start_time, deadline_time, first_submit_time, retake_deadline, first_score, retake_score, final_score, create_dept, create_by, create_time, update_by, update_time)
VALUES
(4001, '000000', 2001, 103, 'RETAKE_AVAILABLE', 1,
 DATE_SUB(NOW(), INTERVAL 40 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 40 MINUTE), INTERVAL 60 MINUTE),
 DATE_SUB(NOW(), INTERVAL 20 MINUTE), DATE_ADD(DATE_SUB(NOW(), INTERVAL 20 MINUTE), INTERVAL 180 MINUTE),
 50, NULL, NULL, 103, 103, DATE_SUB(NOW(), INTERVAL 40 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(4002, '000000', 2003, 102, 'PASSED', 1,
 DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 30 MINUTE),
 DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 20 MINUTE), NULL,
 80, NULL, 80, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 20 MINUTE)),
(4003, '000000', 2003, 103, 'ABSENT', 1,
 DATE_SUB(NOW(), INTERVAL 5 DAY), DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 30 MINUTE),
 DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 15 MINUTE),
 DATE_ADD(DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 15 MINUTE), INTERVAL 180 MINUTE),
 50, NULL, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 195 MINUTE));

-- ------------------------------------------------------------
-- 5. 作答明细
-- ------------------------------------------------------------
-- 记录 4001（student02 在 2001 首考）：单选 5 题全对 = 50 分，多选/判断均错误或未答
INSERT IGNORE INTO exam_answer
(id, tenant_id, record_id, paper_id, question_id, attempt_no, my_answer, is_correct, score, create_dept, create_by, create_time, update_by, update_time)
VALUES
(5001, '000000', 4001, 2001, 3001, 1, 'B', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(5002, '000000', 4001, 2001, 3002, 1, 'A', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(5003, '000000', 4001, 2001, 3003, 1, 'B', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(5004, '000000', 4001, 2001, 3004, 1, 'A', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(5005, '000000', 4001, 2001, 3005, 1, 'A', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(5006, '000000', 4001, 2001, 3006, 1, 'AC', 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(5007, '000000', 4001, 2001, 3007, 1, 'AB', 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(5008, '000000', 4001, 2001, 3008, 1, NULL, 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(5009, '000000', 4001, 2001, 3009, 1, 'A', 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE)),
(5010, '000000', 4001, 2001, 3010, 1, 'B', 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, DATE_SUB(NOW(), INTERVAL 20 MINUTE));

-- 记录 4002（student01 在 2003 首考）：80 分，通过
INSERT IGNORE INTO exam_answer
(id, tenant_id, record_id, paper_id, question_id, attempt_no, my_answer, is_correct, score, create_dept, create_by, create_time, update_by, update_time)
VALUES
(5101, '000000', 4002, 2003, 3201, 1, 'B', 1, 10, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5102, '000000', 4002, 2003, 3202, 1, 'A', 1, 10, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5103, '000000', 4002, 2003, 3203, 1, 'B', 1, 10, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5104, '000000', 4002, 2003, 3204, 1, 'A', 1, 10, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5105, '000000', 4002, 2003, 3205, 1, 'B', 0, 0, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5106, '000000', 4002, 2003, 3206, 1, 'ACD', 1, 10, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5107, '000000', 4002, 2003, 3207, 1, 'ABD', 1, 10, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5108, '000000', 4002, 2003, 3208, 1, 'A', 0, 0, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5109, '000000', 4002, 2003, 3209, 1, 'B', 1, 10, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5110, '000000', 4002, 2003, 3210, 1, 'A', 1, 10, 103, 102, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY));

-- 记录 4003（student02 在 2003 首考）：50 分，之后补考超时缺考，保留首考作答
INSERT IGNORE INTO exam_answer
(id, tenant_id, record_id, paper_id, question_id, attempt_no, my_answer, is_correct, score, create_dept, create_by, create_time, update_by, update_time)
VALUES
(5201, '000000', 4003, 2003, 3201, 1, 'B', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5202, '000000', 4003, 2003, 3202, 1, 'A', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5203, '000000', 4003, 2003, 3203, 1, 'B', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5204, '000000', 4003, 2003, 3204, 1, 'A', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5205, '000000', 4003, 2003, 3205, 1, 'A', 1, 10, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5206, '000000', 4003, 2003, 3206, 1, 'AC', 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5207, '000000', 4003, 2003, 3207, 1, 'AB', 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5208, '000000', 4003, 2003, 3208, 1, NULL, 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5209, '000000', 4003, 2003, 3209, 1, 'A', 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY)),
(5210, '000000', 4003, 2003, 3210, 1, 'B', 0, 0, 103, 103, DATE_SUB(NOW(), INTERVAL 5 DAY), NULL, DATE_SUB(NOW(), INTERVAL 5 DAY));

-- ------------------------------------------------------------
-- 6. 交卷结果消息消费流水示例
-- ------------------------------------------------------------
INSERT IGNORE INTO exam_result_log
(id, tenant_id, record_id, attempt_no, paper_id, user_id, score, passed, payload, create_dept, create_by, create_time, update_by, update_time)
VALUES
(6001, '000000', 4001, 1, 2001, 103, 50, 0, '{"recordId":4001,"paperId":2001,"userId":103,"attemptNo":1,"score":50,"passScore":60,"passed":false,"retakeAvailable":true,"autoSubmit":false}', 103, -1, DATE_SUB(NOW(), INTERVAL 20 MINUTE), NULL, NULL),
(6002, '000000', 4002, 1, 2003, 102, 80, 1, '{"recordId":4002,"paperId":2003,"userId":102,"attemptNo":1,"score":80,"passScore":60,"passed":true,"retakeAvailable":false,"autoSubmit":false}', 103, -1, DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 20 MINUTE), NULL, NULL),
(6003, '000000', 4003, 1, 2003, 103, 50, 0, '{"recordId":4003,"paperId":2003,"userId":103,"attemptNo":1,"score":50,"passScore":60,"passed":false,"retakeAvailable":true,"autoSubmit":false}', 103, -1, DATE_ADD(DATE_SUB(NOW(), INTERVAL 5 DAY), INTERVAL 15 MINUTE), NULL, NULL);
