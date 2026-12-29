package org.dromara.exam.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.dromara.exam.domain.bo.AnswerBo;
import org.dromara.exam.domain.vo.ExamDetailVo;
import org.dromara.exam.domain.vo.MyExamVo;
import org.dromara.exam.domain.vo.SubmitResultVo;
import org.dromara.exam.domain.vo.TakePaperVo;
import org.dromara.exam.service.IExamRecordService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 学生考试接口
 *
 * @author spring-exam-test
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/my")
public class StudentExamController extends BaseController {

    private final IExamRecordService examRecordService;

    @SaCheckPermission("exam:my:list")
    @GetMapping("/list")
    public R<List<MyExamVo>> list() {
        return R.ok(examRecordService.selectMyExamList());
    }

    @SaCheckPermission("exam:my:start")
    @PostMapping("/start/{paperId}")
    public R<TakePaperVo> start(@PathVariable Long paperId) {
        return R.ok(examRecordService.startExam(paperId));
    }

    @SaCheckPermission("exam:my:start")
    @GetMapping("/take/{recordId}")
    public R<TakePaperVo> take(@PathVariable Long recordId) {
        return R.ok(examRecordService.getTakePaper(recordId));
    }

    @SaCheckPermission("exam:my:save")
    @PostMapping("/answer")
    public R<Void> saveAnswer(@RequestBody AnswerBo bo) {
        examRecordService.saveAnswer(bo);
        return R.ok();
    }

    @SaCheckPermission("exam:my:submit")
    @PostMapping("/submit/{recordId}")
    public R<SubmitResultVo> submit(@PathVariable Long recordId) {
        return R.ok(examRecordService.submitExam(recordId));
    }

    @SaCheckPermission("exam:my:query")
    @GetMapping("/detail/{recordId}")
    public R<ExamDetailVo> detail(@PathVariable Long recordId) {
        return R.ok(examRecordService.selectExamDetail(recordId));
    }
}
