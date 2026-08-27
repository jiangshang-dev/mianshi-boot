package org.jeecg.modules.mianshi.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.shiro.SecurityUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.mianshi.entity.CoInbox;
import org.jeecg.modules.mianshi.service.CoInboxService;
import org.jeecg.modules.mianshi.vo.CoInboxSendRequest;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "码上Offer-站内信")
@RestController
@RequestMapping("/mianshi/inbox")
public class CoInboxAdminController {

    private final CoInboxService inboxService;

    public CoInboxAdminController(CoInboxService inboxService) {
        this.inboxService = inboxService;
    }

    @Operation(summary = "站内信-分页")
    @GetMapping("/list")
    public Result<IPage<CoInbox>> list(CoInbox query,
                                       @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                       @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                       HttpServletRequest req) {
        QueryWrapper<CoInbox> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByDesc("create_time");
        return Result.OK(inboxService.page(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "站内信-发送")
    @Operation(summary = "站内信-发送给全部或指定用户")
    @PostMapping("/send")
    public Result<CoInbox> send(@RequestBody CoInboxSendRequest request) {
        return Result.OK(inboxService.send(request, currentUsername()));
    }

    private String currentUsername() {
        Object principal = SecurityUtils.getSubject().getPrincipal();
        if (principal instanceof LoginUser user) {
            return user.getUsername();
        }
        return "admin";
    }
}
