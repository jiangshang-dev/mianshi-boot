package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.mianshi.service.CoCategoryService;
import org.jeecg.modules.mianshi.vo.CategoryVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@RequiredArgsConstructor
public class CoCategoryAppController {

    private final CoCategoryService categoryService;

    @AutoLog(value = "App题库-分类列表")
    @Operation(summary = "题库分类列表")
    @GetMapping
    public Result<List<CategoryVo>> list() {
        return Result.OK(categoryService.listAppCategories());
    }
}
