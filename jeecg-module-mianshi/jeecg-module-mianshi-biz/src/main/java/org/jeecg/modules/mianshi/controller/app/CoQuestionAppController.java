package org.jeecg.modules.mianshi.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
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
    @Operation(summary = "题目关键词搜索")
    @GetMapping("/search")
    public Result<List<QuestionAppVo>> search(@RequestParam(value = "q", required = false) String q,
                                              @RequestParam(value = "keyword", required = false) String keyword) {
        String key = q != null && !q.isBlank() ? q : keyword;
        return Result.OK(questionService.search(key));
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

    @AutoLog(value = "App题目-分页列表")
    @Operation(summary = "题库分页列表（分类直出，每页默认30）")
    @GetMapping
    public Result<IPage<QuestionAppVo>> list(@RequestParam(required = false) String categoryId,
                                             @RequestParam(required = false) String difficulty,
                                             @RequestParam(defaultValue = "1") Integer pageNo,
                                             @RequestParam(defaultValue = "30") Integer pageSize) {
        return Result.OK(questionService.pageForApp(categoryId, difficulty, pageNo, pageSize));
    }
}
