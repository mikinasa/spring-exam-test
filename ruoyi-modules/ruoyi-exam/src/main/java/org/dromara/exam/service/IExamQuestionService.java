package org.dromara.exam.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.exam.domain.bo.ExamQuestionBo;
import org.dromara.exam.domain.vo.ExamQuestionVo;

import java.util.List;

/**
 * 题库服务
 *
 * @author spring-exam-test
 */
public interface IExamQuestionService {

    /**
     * 分页查询题目
     */
    TableDataInfo<ExamQuestionVo> selectPageQuestionList(ExamQuestionBo bo, PageQuery pageQuery);

    /**
     * 查询题目详情
     */
    ExamQuestionVo selectQuestionById(Long id);

    /**
     * 新增题目
     */
    Long insertQuestion(ExamQuestionBo bo);

    /**
     * 编辑题目
     */
    void updateQuestion(ExamQuestionBo bo);

    /**
     * 批量删除题目（逻辑删除，被试卷引用的题目不允许删除）
     */
    void deleteQuestionByIds(List<Long> ids);
}
