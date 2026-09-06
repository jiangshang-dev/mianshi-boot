package org.jeecg.modules.mianshi.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.mianshi.service.CoQuestionService;
import org.jeecg.modules.mianshi.vo.QuestionAppVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/questions")
@RequiredArgsConstructor
public class CoQuestionAppController {

    private final CoQuestionService questionService;

    @AutoLog(value = "App题目-热门")
    @Operation(summary = "首页热门题目")
    @GetMapping("/hot")
    public Result<List<QuestionAppVo>> hot(@RequestParam(defaultValue = "8") int limit) {
        return Result.OK(questionService.listHot(limit));
    }

    @AutoLog(value = "App题目-搜索")
    @Operation(summary = "App首页全局搜索题目")
    @GetMapping("/search")
    public Result<List<QuestionAppVo>> search(@RequestParam("q") String q) {
        return Result.OK(questionService.search(q));
    }

    @AutoLog(value = "App题目-详情")
    @Operation(summary = "题目详情")
    @GetMapping("/{id}")
    public Result<QuestionAppVo> detail(@PathVariable String id) {
        QuestionAppVo vo = questionService.getDetail(id);
        if (vo == null) {
            return Result.error("题目不存在");
        }
        return Result.OK(vo);
    }

    @AutoLog(value = "App题目-分类列表")
    @Operation(summary = "分类下题目列表")
    @GetMapping
    public Result<List<QuestionAppVo>> list(@RequestParam String categoryId) {
        if (StringUtils.isBlank(categoryId)) {
            return Result.error("categoryId 不能为空");
        }
        return Result.OK(questionService.listByCategory(categoryId));
    }
}
