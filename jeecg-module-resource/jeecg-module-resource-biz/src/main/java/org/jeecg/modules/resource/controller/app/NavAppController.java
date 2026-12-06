package org.jeecg.modules.resource.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.resource.service.NavAppService;
import org.jeecg.modules.resource.vo.NavGroupVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Tag(name = "码上Offer-导航网站")
@RestController
@RequestMapping("/api/nav")
@RequiredArgsConstructor
public class NavAppController {

    private final NavAppService navAppService;

    @Operation(summary = "导航分类与站点")
    @GetMapping("/groups")
    public Result<List<NavGroupVo>> groups() {
        return Result.OK(navAppService.groups());
    }
}
