package org.jeecg.modules.cdsearch.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.cdsearch.es.CdDocSearchDoc;
import org.jeecg.modules.cdsearch.service.impl.CdSearchServiceImpl;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@Tag(name = "云文档搜索")
@RestController
@RequestMapping("/search/docs")
public class CdSearchController {

    @Resource
    private CdSearchServiceImpl searchService;

    @Operation(summary = "标题/正文搜索")
    @GetMapping
    public Result<List<CdDocSearchDoc>> search(@RequestParam String keyword) {
        return Result.OK(searchService.search(keyword));
    }

    @Operation(summary = "写入/更新索引（内部）")
    @PostMapping("/index")
    public Result<String> index(@RequestBody Map<String, String> body) {
        searchService.index(
                body.get("nodeId"),
                body.get("spaceId"),
                body.get("ownerId"),
                body.get("nodeType"),
                body.get("title"),
                body.get("plainText"));
        return Result.OK("ok");
    }
}
