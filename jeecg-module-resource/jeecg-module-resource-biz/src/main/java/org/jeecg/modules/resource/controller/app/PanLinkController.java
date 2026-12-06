package org.jeecg.modules.resource.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.resource.api.PanLinkFacade;
import org.jeecg.modules.resource.api.model.PanLinkUnlockView;
import org.jeecg.modules.resource.api.model.PanLinkView;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "码上Offer-网盘链接")
@RestController
@RequestMapping("/api/pan-links")
@RequiredArgsConstructor
public class PanLinkController {

    private final PanLinkFacade panLinkFacade;
    private final IFdUserService userService;

    @Operation(summary = "内容网盘链接列表（不含明文）")
    @GetMapping("/{contentType}/{contentId}")
    public Result<List<PanLinkView>> list(@PathVariable String contentType, @PathVariable String contentId) {
        return Result.OK(panLinkFacade.list(contentType, contentId));
    }

    @Operation(summary = "解锁网盘链接")
    @PostMapping("/{resourceId}/unlock")
    public Result<PanLinkUnlockView> unlock(@RequestHeader("Authorization") String authorization,
                                            @PathVariable String resourceId) {
        FdUser user = userService.requireActiveUser(authorization);
        return Result.OK(panLinkFacade.unlock(user.getId(), resourceId));
    }
}
