package org.dromara.exam.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import lombok.RequiredArgsConstructor;
import org.dromara.common.mybatis.core.page.PageQuery;
import org.dromara.common.mybatis.core.page.TableDataInfo;
import org.dromara.common.web.core.BaseController;
import org.dromara.exam.domain.vo.ExamScoreVo;
import org.dromara.exam.service.IExamRecordService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 教师成绩查询接口
 *
 * @author spring-exam-test
 */
@RequiredArgsConstructor
@RestController
@RequestMapping("/result")
public class ExamResultController extends BaseController {

    private final IExamRecordService examRecordService;

    @SaCheckPermission("exam:result:list")
    @GetMapping("/list")
    public TableDataInfo<ExamScoreVo> list(@RequestParam Long paperId,
                                           @RequestParam(required = false) String status,
                                           PageQuery pageQuery) {
        return examRecordService.selectScoreList(paperId, status, pageQuery);
    }
}
