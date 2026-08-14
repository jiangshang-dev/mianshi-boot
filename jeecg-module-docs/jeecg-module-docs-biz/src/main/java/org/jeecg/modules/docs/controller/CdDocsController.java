package org.jeecg.modules.docs.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.docs.api.IDocsUserFeignClient;
import org.jeecg.modules.docs.api.IDocsUserResolver;
import org.jeecg.modules.docs.dto.CdCreateNodeDTO;
import org.jeecg.modules.docs.dto.CdSaveContentDTO;
import org.jeecg.modules.docs.entity.CdNode;
import org.jeecg.modules.docs.entity.CdSpace;
import org.jeecg.modules.docs.mongo.CdDocContent;
import org.jeecg.modules.docs.service.ICdDocsService;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * C 端云文档接口，前缀 /docs，网关 lb://jeecg-docs。
 */
@Tag(name = "云文档-C端")
@RestController
@RequestMapping("/docs")
public class CdDocsController {

    @Resource
    private ICdDocsService docsService;
    @Resource
    private IDocsUserResolver userResolver;
    @Resource
    private IDocsUserFeignClient userFeignClient;

    @Operation(summary = "我的文档库")
    @GetMapping("/space/mine")
    public Result<CdSpace> mine(@RequestHeader("Authorization") String authorization) {
        Map<String, Object> u = profile(authorization);
        return Result.OK(docsService.mineSpace(uid(u), nick(u)));
    }

    @Operation(summary = "新建文档/文件夹/多维表格等")
    @PostMapping("/node/create")
    public Result<CdNode> create(@RequestHeader("Authorization") String authorization,
                                 @Validated @RequestBody CdCreateNodeDTO dto) {
        Map<String, Object> u = profile(authorization);
        return Result.OK(docsService.createNode(uid(u), nick(u), avatar(u), dto));
    }

    @Operation(summary = "列表：recent/owned/shared/favorite/folder")
    @GetMapping("/node/list")
    public Result<IPage<CdNode>> list(@RequestHeader("Authorization") String authorization,
                                      @RequestParam(defaultValue = "recent") String tab,
                                      @RequestParam(required = false) String spaceId,
                                      @RequestParam(required = false) String parentId,
                                      @RequestParam(defaultValue = "1") Integer pageNo,
                                      @RequestParam(defaultValue = "20") Integer pageSize) {
        String userId = userResolver.resolveUserId(authorization);
        return Result.OK(docsService.listNodes(userId, tab, spaceId, parentId, pageNo, pageSize));
    }

    @Operation(summary = "侧栏文件树")
    @GetMapping("/node/tree")
    public Result<List<CdNode>> tree(@RequestHeader("Authorization") String authorization,
                                     @RequestParam(required = false) String spaceId) {
        return Result.OK(docsService.tree(userResolver.resolveUserId(authorization), spaceId));
    }

    @Operation(summary = "重命名")
    @PutMapping("/node/{id}/rename")
    public Result<CdNode> rename(@RequestHeader("Authorization") String authorization,
                                 @PathVariable String id,
                                 @RequestParam String title) {
        return Result.OK(docsService.rename(userResolver.resolveUserId(authorization), id, title));
    }

    @Operation(summary = "删除到回收站")
    @DeleteMapping("/node/{id}")
    public Result<String> delete(@RequestHeader("Authorization") String authorization,
                                 @PathVariable String id) {
        docsService.deleteNode(userResolver.resolveUserId(authorization), id);
        return Result.OK("ok");
    }

    @Operation(summary = "收藏/取消")
    @PostMapping("/node/{id}/favorite")
    public Result<String> favorite(@RequestHeader("Authorization") String authorization,
                                   @PathVariable String id,
                                   @RequestParam(defaultValue = "true") boolean add) {
        docsService.favorite(userResolver.resolveUserId(authorization), id, add);
        return Result.OK("ok");
    }

    @Operation(summary = "读取正文")
    @GetMapping("/content/{id}")
    public Result<CdDocContent> content(@RequestHeader("Authorization") String authorization,
                                        @PathVariable String id) {
        return Result.OK(docsService.getContent(userResolver.resolveUserId(authorization), id));
    }

    @Operation(summary = "保存正文（乐观锁 revision）")
    @PutMapping("/content/{id}")
    public Result<CdDocContent> save(@RequestHeader("Authorization") String authorization,
                                     @PathVariable String id,
                                     @RequestBody CdSaveContentDTO dto) {
        return Result.OK(docsService.saveContent(userResolver.resolveUserId(authorization), id, dto));
    }

    private Map<String, Object> profile(String authorization) {
        var r = userFeignClient.getUserInfo(authorization);
        if (r == null || !r.isSuccess() || r.getResult() == null) {
            throw new org.jeecg.common.exception.JeecgBootException("请先登录");
        }
        return r.getResult();
    }

    private String uid(Map<String, Object> u) {
        return String.valueOf(u.get("id"));
    }

    private String nick(Map<String, Object> u) {
        Object n = u.get("nickname");
        if (n == null || String.valueOf(n).isBlank()) {
            n = u.get("username");
        }
        return n == null ? "用户" : String.valueOf(n);
    }

    private String avatar(Map<String, Object> u) {
        Object a = u.get("avatar");
        return a == null ? null : String.valueOf(a);
    }
}
