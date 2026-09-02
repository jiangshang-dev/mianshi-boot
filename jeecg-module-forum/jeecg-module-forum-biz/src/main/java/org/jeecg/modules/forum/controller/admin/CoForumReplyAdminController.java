package org.jeecg.modules.forum.controller.admin;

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
import org.jeecg.modules.forum.entity.CoForumReply;
import org.jeecg.modules.forum.service.CoForumReplyService;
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
import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Tag(name = "码上Offer-广场回帖")
@RestController
@RequestMapping("/mianshi/forumReply")
public class CoForumReplyAdminController extends JeecgController<CoForumReply, CoForumReplyService> {

    @Autowired
    private IFdUserService userService;

    @Operation(summary = "广场回帖-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoForumReply>> list(CoForumReply query,
                                            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                            HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getContent()) && !query.getContent().contains("*")) {
            query.setContent("*" + query.getContent().trim() + "*");
        }
        QueryWrapper<CoForumReply> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        IPage<CoForumReply> page = service.page(new Page<>(pageNo, pageSize), qw);
        fillNames(page.getRecords());
        return Result.OK(page);
    }

    @AutoLog(value = "广场回帖-编辑")
    @Operation(summary = "广场回帖-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoForumReply entity) {
        entity.setUpdateTime(new Date());
        service.updateById(entity);
        log.info("编辑广场回帖 id={} status={}", entity.getId(), entity.getStatus());
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "广场回帖-精华")
    @Operation(summary = "广场回帖-精华")
    @RequestMapping(value = "/toggleFeatured", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> toggleFeatured(@RequestParam String id, @RequestParam Integer featured) {
        int flag = featured != null && featured == 1 ? 1 : 0;
        service.lambdaUpdate()
                .eq(CoForumReply::getId, id)
                .set(CoForumReply::getFeatured, flag)
                .set(CoForumReply::getUpdateTime, new Date())
                .update();
        log.info("广场回帖精华 id={} featured={}", id, flag);
        return Result.OK(flag == 1 ? "已设为精华" : "已取消精华");
    }

    @AutoLog(value = "广场回帖-删除")
    @Operation(summary = "广场回帖-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "广场回帖-批量删除")
    @Operation(summary = "广场回帖-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "广场回帖-按主帖树形")
    @GetMapping("/tree")
    public Result<List<CoForumReply>> tree(@RequestParam String postId) {
        if (StringUtils.isBlank(postId)) {
            return Result.error("主帖不能为空");
        }
        List<CoForumReply> rows = service.lambdaQuery()
                .eq(CoForumReply::getPostId, postId)
                .orderByAsc(CoForumReply::getCreateTime)
                .list();
        fillNames(rows);
        List<CoForumReply> tree = buildTree(rows);
        log.info("广场回帖树 postId={} size={}", postId, rows.size());
        return Result.OK(tree);
    }

    @Operation(summary = "广场回帖-详情")
    @GetMapping("/queryById")
    public Result<CoForumReply> queryById(@RequestParam String id) {
        CoForumReply entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        fillNames(List.of(entity));
        return Result.OK(entity);
    }

    private List<CoForumReply> buildTree(List<CoForumReply> rows) {
        Map<String, CoForumReply> map = new LinkedHashMap<>();
        for (CoForumReply row : rows) {
            row.setChildren(new ArrayList<>());
            map.put(row.getId(), row);
        }
        List<CoForumReply> roots = new ArrayList<>();
        for (CoForumReply row : rows) {
            String parentId = row.getParentId();
            CoForumReply parent = StringUtils.isBlank(parentId) ? null : map.get(parentId);
            if (parent == null) {
                row.setDepth(1);
                roots.add(row);
            } else {
                parent.getChildren().add(row);
            }
        }
        fillDepth(roots, 1);
        return roots;
    }

    private void fillDepth(List<CoForumReply> nodes, int depth) {
        if (nodes == null || nodes.isEmpty()) {
            return;
        }
        for (CoForumReply node : nodes) {
            node.setDepth(depth);
            fillDepth(node.getChildren(), depth + 1);
        }
    }

    private void fillNames(List<CoForumReply> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Set<Long> ids = new HashSet<>();
        for (CoForumReply row : rows) {
            if (row.getUserId() != null) {
                ids.add(row.getUserId());
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, FdUser> users = new HashMap<>();
        for (FdUser user : userService.listByIds(ids)) {
            users.put(user.getId(), user);
        }
        for (CoForumReply row : rows) {
            FdUser user = users.get(row.getUserId());
            if (user != null) {
                row.setNickname(StringUtils.defaultIfBlank(user.getNickname(), user.getUsername()));
            }
        }
    }
}
