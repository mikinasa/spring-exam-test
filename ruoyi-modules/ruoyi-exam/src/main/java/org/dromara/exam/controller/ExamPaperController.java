package org.dromara.exam.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import cn.dev33.satoken.annotation.SaMode;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.exam.domain.bo.ExamQuestionBo;
import org.dromara.exam.domain.bo.PaperBo;
import org.dromara.exam.domain.vo.ExamPaperDetailVo;
import org.dromara.exam.domain.vo.ExamPaperVo;
import org.dromara.exam.domain.vo.ExamQuestionVo;
import org.dromara.exam.service.IExamPaperService;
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
 * 考试/组卷管理接口
 *
 * @author spring-exam-test
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/paper")
public class ExamPaperController extends BaseController {

    private final IExamPaperService paperService;

    private final IExamQuestionService questionService;

    @SaCheckPermission("exam:paper:list")
    @GetMapping("/list")
    public TableDataInfo<ExamPaperVo> list(PaperBo bo, PageQuery pageQuery) {
        return paperService.selectPagePaperList(bo, pageQuery);
    }

    @SaCheckPermission(value = {"exam:paper:add", "exam:paper:edit"}, mode = SaMode.OR)
    @GetMapping("/question/options")
    public TableDataInfo<ExamQuestionVo> questionOptions(ExamQuestionBo bo, PageQuery pageQuery) {
        return questionService.selectPageQuestionList(bo, pageQuery);
    }

    @SaCheckPermission("exam:paper:query")
    @GetMapping("/{id}")
    public R<ExamPaperDetailVo> getInfo(@PathVariable Long id) {
        return R.ok(paperService.selectPaperDetail(id));
    }

    @SaCheckPermission("exam:paper:add")
    @PostMapping
    public R<Long> add(@RequestBody PaperBo bo) {
        return R.ok(paperService.savePaper(bo));
    }

    @SaCheckPermission("exam:paper:edit")
    @PutMapping
    public R<Long> edit(@RequestBody PaperBo bo) {
        return R.ok(paperService.savePaper(bo));
    }

    @SaCheckPermission("exam:paper:remove")
    @DeleteMapping("/{ids}")
    public R<Void> remove(@PathVariable Long[] ids) {
        paperService.deletePaperByIds(Arrays.asList(ids));
        return R.ok();
    }

    @SaCheckPermission("exam:paper:publish")
    @PutMapping("/publish/{id}")
    public R<Void> publish(@PathVariable Long id) {
        paperService.publishPaper(id);
        return R.ok();
    }
}
