package org.dromara.exam.service;

import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.exam.domain.bo.PaperBo;
import org.dromara.exam.domain.vo.ExamPaperDetailVo;
import org.dromara.exam.domain.vo.ExamPaperVo;

import java.util.List;

/**
 * 试卷/考试管理服务
 *
 * @author spring-exam-test
 */
public interface IExamPaperService {

    /**
     * 分页查询当前老师自己的试卷
     */
    TableDataInfo<ExamPaperVo> selectPagePaperList(PaperBo bo, PageQuery pageQuery);

    /**
     * 查询试卷详情（含题目快照）
     */
    ExamPaperDetailVo selectPaperDetail(Long id);

    /**
     * 新增/编辑试卷（草稿保存）
     */
    Long savePaper(PaperBo bo);

    /**
     * 发布考试
     */
    void publishPaper(Long id);

    /**
     * 删除草稿试卷
     */
    void deletePaperByIds(List<Long> ids);
}
