package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.shiro.SecurityUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.mianshi.entity.CoCollectTask;
import org.jeecg.modules.mianshi.service.CoCollectService;
import org.jeecg.modules.mianshi.vo.CoCollectRunRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-智能采集")
@RestController
@RequestMapping("/mianshi/collect")
public class CoCollectAdminController {

    private final CoCollectService collectService;

    public CoCollectAdminController(CoCollectService collectService) {
        this.collectService = collectService;
    }

    @Operation(summary = "智能采集-分页任务")
    @GetMapping("/list")
    public Result<IPage<CoCollectTask>> list(CoCollectTask query,
                                             @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                             @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                             HttpServletRequest req) {
        QueryWrapper<CoCollectTask> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByDesc("create_time");
        return Result.OK(collectService.page(new Page<>(pageNo, pageSize), qw));
    }

    @Operation(summary = "智能采集-最近一条任务")
    @GetMapping("/latest")
    public Result<CoCollectTask> latest() {
        return Result.OK(collectService.latest());
    }

    @AutoLog(value = "智能采集-开始")
    @Operation(summary = "智能采集-按所选分类精准采集")
    @PostMapping("/run")
    public Result<CoCollectTask> run(@RequestBody CoCollectRunRequest request) {
        return Result.OK(collectService.start(request, currentUsername()));
    }

    private String currentUsername() {
        Object principal = SecurityUtils.getSubject().getPrincipal();
        if (principal instanceof LoginUser user) {
            return user.getUsername();
        }
        return "admin";
    }
}
