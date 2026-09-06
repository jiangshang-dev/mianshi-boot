package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.mianshi.service.CoCategoryGroupService;
import org.jeecg.modules.mianshi.vo.CategoryGroupAppVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/category-groups")
@RequiredArgsConstructor
public class CoCategoryGroupAppController {

    private final CoCategoryGroupService categoryGroupService;

    @AutoLog(value = "App题库-分组列表")
    @Operation(summary = "题库分组列表")
    @GetMapping
    public Result<List<CategoryGroupAppVo>> list() {
        return Result.OK(categoryGroupService.listAppSections());
    }
}
