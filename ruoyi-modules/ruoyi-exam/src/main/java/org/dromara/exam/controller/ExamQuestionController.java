package org.dromara.exam.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.exam.domain.bo.ExamQuestionBo;
import org.dromara.exam.domain.vo.ExamQuestionVo;
import org.dromara.exam.service.IExamQuestionService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;

/**
 * 题库管理接口
 *
 * @author spring-exam-test
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/question")
public class ExamQuestionController extends BaseController {

    private final IExamQuestionService questionService;

    @SaCheckPermission("exam:question:list")
    @GetMapping("/list")
    public TableDataInfo<ExamQuestionVo> list(ExamQuestionBo bo, PageQuery pageQuery) {
        return questionService.selectPageQuestionList(bo, pageQuery);
    }

    @SaCheckPermission("exam:question:query")
    @GetMapping("/{id}")
    public R<ExamQuestionVo> getInfo(@PathVariable Long id) {
        return R.ok(questionService.selectQuestionById(id));
    }

    @SaCheckPermission("exam:question:add")
    @PostMapping
    public R<Long> add(@RequestBody ExamQuestionBo bo) {
        return R.ok(questionService.insertQuestion(bo));
    }

    @SaCheckPermission("exam:question:edit")
    @PutMapping
    public R<Void> edit(@RequestBody ExamQuestionBo bo) {
        questionService.updateQuestion(bo);
        return R.ok();
    }

    @SaCheckPermission("exam:question:remove")
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        questionService.deleteQuestionByIds(Arrays.asList(ids));
        return R.ok();
    }
}
