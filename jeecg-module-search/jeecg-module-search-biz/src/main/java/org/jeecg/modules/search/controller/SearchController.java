package org.jeecg.modules.search.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.search.service.AppSearchService;
import org.jeecg.modules.search.vo.GlobalSearchResultVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * App 首页全局搜索接口
 * 优先使用 Jeecg Boot 的 JeecgElasticsearchTemplate 查 ES（localhost:9200）
 */
@Slf4j
@Tag(name = "码上Offer-全局搜索")
@RestController
@RequestMapping("/api")
public class SearchController {

    /** 搜索业务 */
    @Resource
    private AppSearchService appSearchService;

    /**
     * App 首页搜索：书籍、专栏、题目、论坛
     * 返回结果带 type / typeLabel，并按类型分好数组，便于前端 Tab
     */
    @AutoLog(value = "App首页搜索")
    @Operation(summary = "App首页全局搜索")
    @GetMapping("/search")
    public Result<GlobalSearchResultVo> search(@RequestParam("keyword") String keyword,
                                               @RequestParam(name = "size", defaultValue = "30") Integer size) {
        // 打点日志
        log.info("App全局搜索 keyword={} size={}", keyword, size);
        // 调 ES 搜索服务
        GlobalSearchResultVo data = appSearchService.search(keyword, size);
        // 统一 Result 包装返回
        return Result.OK(data);
    }
}
