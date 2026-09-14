package org.jeecg.modules.cs.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.shiro.SecurityUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.vo.LoginUser;
import org.jeecg.modules.cs.dto.CsSendDTO;
import org.jeecg.modules.cs.entity.CoCsMessage;
import org.jeecg.modules.cs.entity.CoCsSession;
import org.jeecg.modules.cs.service.CsChatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "码上Offer-在线客服-管理端")
@RestController
@RequestMapping("/mianshi/cs")
@RequiredArgsConstructor
public class CsAdminController {

    private final CsChatService chatService;

    @AutoLog(value = "客服管理-会话列表")
    @Operation(summary = "会话分页")
    @GetMapping("/session/list")
    public Result<IPage<CoCsSession>> list(@RequestParam(required = false) Integer status,
                                           @RequestParam(defaultValue = "1") Integer pageNo,
                                           @RequestParam(defaultValue = "20") Integer pageSize) {
        return Result.OK(chatService.adminPage(status, pageNo, pageSize));
    }

    @AutoLog(value = "客服管理-消息")
    @Operation(summary = "会话消息")
    @GetMapping("/session/{id}/messages")
    public Result<List<CoCsMessage>> messages(@PathVariable String id,
                                              @RequestParam(defaultValue = "200") Integer limit) {
        chatService.markAgentRead(id);
        return Result.OK(chatService.listMessages(id, limit));
    }

    @AutoLog(value = "客服管理-接入")
    @Operation(summary = "客服接入会话")
    @PostMapping("/session/{id}/claim")
    public Result<CoCsSession> claim(@PathVariable String id) {
        LoginUser login = current();
        return Result.OK(chatService.claim(id, login.getId(), displayName(login)));
    }

    @AutoLog(value = "客服管理-回复")
    @Operation(summary = "客服发消息")
    @PostMapping("/session/{id}/messages")
    public Result<CoCsMessage> send(@PathVariable String id, @RequestBody CsSendDTO dto) {
        LoginUser login = current();
        return Result.OK(chatService.agentSend(id, login.getId(), displayName(login),
                dto == null ? null : dto.getContent()));
    }

    @AutoLog(value = "客服管理-关闭")
    @Operation(summary = "关闭会话")
    @PostMapping("/session/{id}/close")
    public Result<CoCsSession> close(@PathVariable String id) {
        LoginUser login = current();
        return Result.OK(chatService.closeSession(id, "agent:" + login.getId()));
    }

    private LoginUser current() {
        Object principal = SecurityUtils.getSubject().getPrincipal();
        if (!(principal instanceof LoginUser)) {
            throw new org.jeecg.common.exception.JeecgBootException("请先登录管理后台");
        }
        return (LoginUser) principal;
    }

    private String displayName(LoginUser login) {
        // 用户侧统一展示「在线客服」，不暴露管理员真实姓名
        return "在线客服";
    }
}
