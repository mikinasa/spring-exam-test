package org.dromara.exam.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.exception.ServiceException;
import org.dromara.common.core.utils.StringUtils;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.exam.domain.ExamPaperQuestion;
import org.dromara.exam.domain.ExamQuestion;
import org.dromara.exam.domain.bo.ExamQuestionBo;
import org.dromara.exam.domain.vo.ExamQuestionVo;
import org.dromara.exam.enums.QuestionType;
import org.dromara.exam.mapper.ExamPaperQuestionMapper;
import org.dromara.exam.mapper.ExamQuestionMapper;
import org.dromara.exam.service.IExamQuestionService;
import org.dromara.exam.util.ExamUtils;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * 题库服务实现
 *
 * @author spring-exam-test
 */
@RequiredArgsConstructor
@Service
public class ExamQuestionServiceImpl implements IExamQuestionService {

    private final ExamQuestionMapper baseMapper;

    private final ExamPaperQuestionMapper paperQuestionMapper;

    @Override
    public TableDataInfo<ExamQuestionVo> selectPageQuestionList(ExamQuestionBo bo, PageQuery pageQuery) {
        LambdaQueryWrapper<ExamQuestion> lqw = Wrappers.lambdaQuery();
        if (bo != null) {
            lqw.eq(StringUtils.isNotBlank(bo.getQuestionType()), ExamQuestion::getQuestionType, bo.getQuestionType());
            lqw.like(StringUtils.isNotBlank(bo.getContent()), ExamQuestion::getContent, bo.getContent());
        }
        lqw.orderByDesc(ExamQuestion::getCreateTime).orderByDesc(ExamQuestion::getId);
        Page<ExamQuestion> page = baseMapper.selectPage(pageQuery.build(), lqw);
        List<ExamQuestionVo> voList = new ArrayList<>();
        for (ExamQuestion question : page.getRecords()) {
            voList.add(toVo(question));
        }
        Page<ExamQuestionVo> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(voList);
        return TableDataInfo.build(voPage);
    }

    @Override
    public ExamQuestionVo selectQuestionById(Long id) {
        ExamQuestion question = baseMapper.selectById(id);
        if (question == null) {
            throw new ServiceException("题目不存在");
        }
        return toVo(question);
    }

    @Override
    public Long insertQuestion(ExamQuestionBo bo) {
        ExamQuestion entity = validateAndBuild(bo);
        baseMapper.insert(entity);
        return entity.getId();
    }

    @Override
    public void updateQuestion(ExamQuestionBo bo) {
        if (bo == null || bo.getId() == null) {
            throw new ServiceException("题目ID不能为空");
        }
        ExamQuestion existing = baseMapper.selectById(bo.getId());
        if (existing == null) {
            throw new ServiceException("题目不存在");
        }
        ExamQuestion entity = validateAndBuild(bo);
        entity.setId(bo.getId());
        baseMapper.updateById(entity);
    }

    @Override
    public void deleteQuestionByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        boolean referenced = paperQuestionMapper.exists(new LambdaQueryWrapper<ExamPaperQuestion>()
            .in(ExamPaperQuestion::getQuestionId, ids));
        if (referenced) {
            throw new ServiceException("该题目已被试卷引用，无法删除");
        }
        for (Long id : ids) {
            baseMapper.deleteById(id);
        }
    }

    private ExamQuestion validateAndBuild(ExamQuestionBo bo) {
        if (bo == null) {
            throw new ServiceException("题目信息不能为空");
        }
        if (StringUtils.isBlank(bo.getQuestionType())) {
            throw new ServiceException("题型不能为空");
        }
        QuestionType type = QuestionType.of(bo.getQuestionType().trim());
        String content = bo.getContent() == null ? "" : bo.getContent().trim();
        if (StringUtils.isBlank(content)) {
            throw new ServiceException("题干不能为空");
        }
        if (content.length() > 1000) {
            throw new ServiceException("题干长度不能超过1000个字符");
        }

        ExamQuestion entity = new ExamQuestion();
        entity.setQuestionType(type.name());
        entity.setContent(content);

        if (type == QuestionType.JUDGE) {
            entity.setOptionA("是");
            entity.setOptionB("否");
            entity.setOptionC(null);
            entity.setOptionD(null);
        } else {
            if (StringUtils.isBlank(bo.getOptionA()) || StringUtils.isBlank(bo.getOptionB())
                || StringUtils.isBlank(bo.getOptionC()) || StringUtils.isBlank(bo.getOptionD())) {
                throw new ServiceException("A~D 四个选项均不能为空");
            }
            entity.setOptionA(bo.getOptionA().trim());
            entity.setOptionB(bo.getOptionB().trim());
            entity.setOptionC(bo.getOptionC().trim());
            entity.setOptionD(bo.getOptionD().trim());
        }

        String correctAnswer = ExamUtils.normalizeAndValidateCorrectAnswer(type.name(), bo.getCorrectAnswer());
        entity.setCorrectAnswer(correctAnswer);
        entity.setAnalysis(bo.getAnalysis() == null ? null : bo.getAnalysis().trim());
        entity.setDelFlag("0");
        return entity;
    }

    private ExamQuestionVo toVo(ExamQuestion entity) {
        ExamQuestionVo vo = new ExamQuestionVo();
        vo.setId(entity.getId());
        vo.setQuestionType(entity.getQuestionType());
        vo.setContent(entity.getContent());
        vo.setOptionA(entity.getOptionA());
        vo.setOptionB(entity.getOptionB());
        vo.setOptionC(entity.getOptionC());
        vo.setOptionD(entity.getOptionD());
        vo.setCorrectAnswer(entity.getCorrectAnswer());
        vo.setAnalysis(entity.getAnalysis());
        vo.setCreateTime(ExamUtils.toLocalDateTime(entity.getCreateTime()));
        vo.setUpdateTime(ExamUtils.toLocalDateTime(entity.getUpdateTime()));
        return vo;
    }
}
