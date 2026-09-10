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
import org.jeecg.modules.forum.entity.CoForumCategory;
import org.jeecg.modules.forum.entity.CoForumPost;
import org.jeecg.modules.forum.service.CoForumCategoryService;
import org.jeecg.modules.forum.service.CoForumPostService;
import org.jeecg.modules.forum.service.ForumPostRewardService;
import org.jeecg.modules.search.dto.SearchSyncMessage;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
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

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Tag(name = "码上Offer-广场主帖")
@RestController
@RequestMapping("/mianshi/forumPost")
public class CoForumPostAdminController extends JeecgController<CoForumPost, CoForumPostService> {

    @Autowired
    private CoForumCategoryService categoryService;
    @Autowired
    private IFdUserService userService;
    @Autowired
    private ForumPostRewardService forumPostRewardService;

    /** 广场主帖增删改后发 MQ，供 ES 搜索索引消费 */
    @Autowired
    private SearchSyncProducer searchSyncProducer;

    @Operation(summary = "广场主帖-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoForumPost>> list(CoForumPost query,
                                           @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                           @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                           HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getTitle()) && !query.getTitle().contains("*")) {
            query.setTitle("*" + query.getTitle().trim() + "*");
        }
        QueryWrapper<CoForumPost> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        IPage<CoForumPost> page = service.page(new Page<>(pageNo, pageSize), qw);
        fillLabels(page.getRecords());
        return Result.OK(page);
    }

    @AutoLog(value = "广场主帖-编辑")
    @Operation(summary = "广场主帖-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoForumPost entity) {
        if (entity.getPinned() == null) {
            entity.setPinned(0);
        }
        entity.setUpdateTime(new Date());
        service.updateById(entity);
        CoForumPost latest = service.getById(entity.getId());
        if (latest != null) {
            forumPostRewardService.onApproved(latest);
            // 编辑/审核后同步搜索（PUBLIC=1 可搜，PENDING/REJECTED 消费端会删）
            publishForumSearch(latest);
        }
        log.info("编辑广场主帖 id={} pinned={} status={}", entity.getId(), entity.getPinned(), entity.getStatus());
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "广场主帖-精华")
    @Operation(summary = "广场主帖-精华")
    @RequestMapping(value = "/toggleFeatured", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> toggleFeatured(@RequestParam String id, @RequestParam Integer featured) {
        int flag = featured != null && featured == 1 ? 1 : 0;
        service.lambdaUpdate()
                .eq(CoForumPost::getId, id)
                .set(CoForumPost::getFeatured, flag)
                .set(CoForumPost::getUpdateTime, new Date())
                .update();
        log.info("广场主帖精华 id={} featured={}", id, flag);
        return Result.OK(flag == 1 ? "已设为精华" : "已取消精华");
    }

    @AutoLog(value = "广场主帖-删除")
    @Operation(summary = "广场主帖-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        // 删除广场帖：通知 ES 删文档
        searchSyncProducer.sendDelete(SearchSyncMessage.TYPE_FORUM, id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "广场主帖-批量删除")
    @Operation(summary = "广场主帖-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        java.util.List<String> idList = Arrays.asList(ids.split(","));
        service.removeByIds(idList);
        // 批量删除逐条发 MQ
        for (String id : idList) {
            searchSyncProducer.sendDelete(SearchSyncMessage.TYPE_FORUM, id);
        }
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "广场主帖-详情")
    @GetMapping("/queryById")
    public Result<CoForumPost> queryById(@RequestParam String id) {
        CoForumPost entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        fillLabels(List.of(entity));
        return Result.OK(entity);
    }

    private void fillLabels(List<CoForumPost> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Map<String, String> cats = new HashMap<>();
        for (CoForumCategory cat : categoryService.list()) {
            cats.put(cat.getId(), cat.getName());
        }
        Set<Long> ids = new HashSet<>();
        for (CoForumPost row : rows) {
            row.setCategoryName(cats.getOrDefault(row.getCategoryId(), ""));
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
        for (CoForumPost row : rows) {
            FdUser user = users.get(row.getUserId());
            if (user != null) {
                row.setNickname(StringUtils.defaultIfBlank(user.getNickname(), user.getUsername()));
            }
        }
    }

    /**
     * 组装广场搜索消息并投递 MQ
     */
    private void publishForumSearch(CoForumPost post) {
        // 空对象不处理
        if (post == null || StringUtils.isBlank(post.getId())) {
            return;
        }
        // 解析分类名
        String catName = post.getCategoryName();
        if (StringUtils.isBlank(catName) && StringUtils.isNotBlank(post.getCategoryId())) {
            CoForumCategory cat = categoryService.getById(post.getCategoryId());
            catName = cat != null ? cat.getName() : "";
        }
        // 解析昵称
        String nickname = post.getNickname();
        if (StringUtils.isBlank(nickname) && post.getUserId() != null) {
            FdUser user = userService.getById(post.getUserId());
            if (user != null) {
                nickname = StringUtils.defaultIfBlank(user.getNickname(), user.getUsername());
            }
        }
        // 发 SAVE（仅 STATUS_PUBLIC=1 可搜，其它消费端会删）
        searchSyncProducer.sendSave(SearchSyncMessages.forum(
                post.getId(), post.getTitle(), post.getContent(), nickname, catName, post.getStatus()));
    }
}
