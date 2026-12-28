package org.dromara.exam.controller;

import org.dromara.common.core.domain.R;
import org.dromara.common.web.core.BaseController;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 健康检查接口，用于验证网关路由与服务连通
 *
 * @author spring-exam-test
 */
@RestController
@RequestMapping("/health")
public class HealthController extends BaseController {

    @GetMapping
    public R<String> health() {
        return R.ok("ruoyi-exam service is running");
    }
}
