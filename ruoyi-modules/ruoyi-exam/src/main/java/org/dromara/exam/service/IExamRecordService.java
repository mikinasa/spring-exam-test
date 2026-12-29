package org.dromara.exam.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.exam.domain.bo.AnswerBo;
import org.dromara.exam.domain.vo.ExamDetailVo;
import org.dromara.exam.domain.vo.ExamScoreVo;
import org.dromara.exam.domain.vo.MyExamVo;
import org.dromara.exam.domain.vo.SubmitResultVo;
import org.dromara.exam.domain.vo.TakePaperVo;

import java.util.List;

/**
 * 学生考试与成绩查询服务
 *
 * @author spring-exam-test
 */
public interface IExamRecordService {

    /**
     * 我的考试列表
     */
    List<MyExamVo> selectMyExamList();

    /**
     * 开始/继续考试，开始/继续补考
     */
    TakePaperVo startExam(Long paperId);

    /**
     * 刷新后重新获取答题卷面与已保存答案
     */
    TakePaperVo getTakePaper(Long recordId);

    /**
     * 保存单题答案
     */
    void saveAnswer(AnswerBo bo);

    /**
     * 学生手动交卷（幂等）
     */
    SubmitResultVo submitExam(Long recordId);

    /**
     * 定时任务自动交卷
     */
    SubmitResultVo autoSubmit(Long recordId);

    /**
     * 学生成绩详情
     */
    ExamDetailVo selectExamDetail(Long recordId);

    /**
     * 教师按试卷查询学生成绩列表
     */
    TableDataInfo<ExamScoreVo> selectScoreList(Long paperId, String status, PageQuery pageQuery);
}
