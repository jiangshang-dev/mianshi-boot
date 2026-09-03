package org.jeecg.modules.blog.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.blog.entity.CoBlogArticle;
import org.jeecg.modules.blog.entity.CoBlogComment;
import org.jeecg.modules.blog.service.BlogCommentAppService;
import org.jeecg.modules.blog.service.CoBlogArticleService;
import org.jeecg.modules.blog.service.CoBlogCommentService;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Tag(name = "码上Offer-专栏评论")
@RestController
@RequestMapping("/mianshi/blogComment")
public class CoBlogCommentAdminController extends JeecgController<CoBlogComment, CoBlogCommentService> {

    @Autowired
    private IFdUserService userService;
    @Autowired
    private CoBlogArticleService articleService;
    @Autowired
    private BlogCommentAppService commentAppService;

    @Operation(summary = "专栏评论-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoBlogComment>> list(CoBlogComment query,
                                             @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                             @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                             HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getContent()) && !query.getContent().contains("*")) {
            query.setContent("*" + query.getContent().trim() + "*");
        }
        QueryWrapper<CoBlogComment> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        IPage<CoBlogComment> page = service.page(new Page<>(pageNo, pageSize), qw);
        fillExtras(page.getRecords());
        return Result.OK(page);
    }

    @AutoLog(value = "专栏评论-编辑")
    @Operation(summary = "专栏评论-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoBlogComment entity) {
        entity.setUpdateTime(new Date());
        service.updateById(entity);
        log.info("编辑专栏评论 id={} status={}", entity.getId(), entity.getStatus());
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "专栏评论-删除")
    @Operation(summary = "专栏评论-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        commentAppService.deleteWithReplies(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "专栏评论-批量删除")
    @Operation(summary = "专栏评论-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        for (String id : ids.split(",")) {
            commentAppService.deleteWithReplies(id);
        }
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "专栏评论-按文章树形")
    @GetMapping("/tree")
    public Result<List<CoBlogComment>> tree(@RequestParam String articleId) {
        if (StringUtils.isBlank(articleId)) {
            return Result.error("文章不能为空");
        }
        List<CoBlogComment> rows = service.lambdaQuery()
                .eq(CoBlogComment::getArticleId, articleId)
                .orderByAsc(CoBlogComment::getCreateTime)
                .list();
        fillExtras(rows);
        List<CoBlogComment> tree = buildTree(rows);
        log.info("专栏评论树 articleId={} size={}", articleId, rows.size());
        return Result.OK(tree);
    }

    @Operation(summary = "专栏评论-详情")
    @GetMapping("/queryById")
    public Result<CoBlogComment> queryById(@RequestParam String id) {
        CoBlogComment entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        fillExtras(List.of(entity));
        return Result.OK(entity);
    }

    private List<CoBlogComment> buildTree(List<CoBlogComment> rows) {
        Map<String, CoBlogComment> map = new LinkedHashMap<>();
        for (CoBlogComment row : rows) {
            row.setChildren(new ArrayList<>());
            map.put(row.getId(), row);
        }
        List<CoBlogComment> roots = new ArrayList<>();
        for (CoBlogComment row : rows) {
            String parentId = row.getParentId();
            CoBlogComment parent = StringUtils.isBlank(parentId) ? null : map.get(parentId);
            if (parent == null) {
                roots.add(row);
            } else {
                parent.getChildren().add(row);
            }
        }
        fillDepth(roots, 1);
        return roots;
    }

    private void fillDepth(List<CoBlogComment> nodes, int depth) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        for (CoBlogComment node : nodes) {
            node.setDepth(depth);
            fillDepth(node.getChildren(), depth + 1);
        }
    }

    private void fillExtras(List<CoBlogComment> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Set<Long> userIds = new HashSet<>();
        Set<String> articleIds = new HashSet<>();
        for (CoBlogComment row : rows) {
            if (row.getUserId() != null) {
                userIds.add(row.getUserId());
            }
            if (StringUtils.isNotBlank(row.getArticleId())) {
                articleIds.add(row.getArticleId());
            }
        }
        Map<Long, FdUser> users = new HashMap<>();
        if (!userIds.isEmpty()) {
            for (FdUser user : userService.listByIds(userIds)) {
                users.put(user.getId(), user);
            }
        }
        Map<String, String> titles = new HashMap<>();
        if (!articleIds.isEmpty()) {
            for (CoBlogArticle article : articleService.listByIds(articleIds)) {
                titles.put(article.getId(), article.getTitle());
            }
        }
        for (CoBlogComment row : rows) {
            FdUser user = users.get(row.getUserId());
            if (user != null) {
                row.setNickname(StringUtils.defaultIfBlank(user.getNickname(), user.getUsername()));
            }
            row.setArticleTitle(titles.getOrDefault(row.getArticleId(), ""));
        }
    }
}
