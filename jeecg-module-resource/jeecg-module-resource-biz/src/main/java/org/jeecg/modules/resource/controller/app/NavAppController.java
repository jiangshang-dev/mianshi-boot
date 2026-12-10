package org.jeecg.modules.resource.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.resource.entity.CoNavUserSite;
import org.jeecg.modules.resource.service.NavAppService;
import org.jeecg.modules.resource.service.NavUserSiteService;
import org.jeecg.modules.resource.vo.NavGroupVo;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "码上Offer-导航网站")
@RestController
@RequestMapping("/api/nav")
@RequiredArgsConstructor
public class NavAppController {

    private final NavAppService navAppService;
    private final NavUserSiteService navUserSiteService;
    private final IFdUserService userService;

    @Operation(summary = "导航分类与站点")
    @GetMapping("/groups")
    public Result<List<NavGroupVo>> groups() {
        return Result.OK(navAppService.groups());
    }

    @Operation(summary = "我的导航列表（仅本人可见）")
    @GetMapping("/my")
    public Result<List<CoNavUserSite>> my(@RequestHeader(value = "Authorization", required = false) String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        return Result.OK(navUserSiteService.list(user.getId()));
    }

    @Operation(summary = "新增或编辑我的导航")
    @PostMapping("/my/save")
    public Result<CoNavUserSite> saveMy(@RequestHeader(value = "Authorization", required = false) String authorization,
                                        @RequestBody CoNavUserSite req) {
        FdUser user = userService.requireActiveUser(authorization);
        if (StringUtils.isBlank(req.getId())) {
            return Result.OK(navUserSiteService.add(user.getId(), req));
        }
        return Result.OK(navUserSiteService.update(user.getId(), req.getId(), req));
    }

    @Operation(summary = "删除我的导航")
    @PostMapping("/my/{id}/delete")
    public Result<String> deleteMy(@RequestHeader(value = "Authorization", required = false) String authorization,
                                   @PathVariable("id") String id) {
        FdUser user = userService.requireActiveUser(authorization);
        navUserSiteService.remove(user.getId(), id);
        return Result.OK("删除成功");
    }
}
