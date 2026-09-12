package org.jeecg.modules.forum.controller.admin;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.forum.entity.CoForumCategory;
import org.jeecg.modules.forum.entity.CoForumPost;
import org.jeecg.modules.forum.service.CoForumCategoryService;
import org.jeecg.modules.forum.service.CoForumPostService;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 广场主帖全量同步到 ES（经 MQ）
 */
@Slf4j
@Tag(name = "广场贴文同步es")
@RestController
@RequestMapping("/mianshi/forumPost")
@RequiredArgsConstructor
public class CoForumSearchController {

    private static final int PAGE_SIZE = 200;

    private final CoForumPostService postService;
    private final CoForumCategoryService categoryService;
    private final IFdUserService userService;
    private final SearchSyncProducer searchSyncProducer;

    @AutoLog(value = "广场-全量同步ES")
    @Operation(summary = "同步全部广场帖子到 ES")
    @PostMapping("/syncEs")
    public Result<String> syncEs() {
        Map<String, String> catNames = loadCategoryNames();
        long total = 0;
        long pageNo = 1;
        while (true) {
            IPage<CoForumPost> page = postService.page(new Page<>(pageNo, PAGE_SIZE));
            List<CoForumPost> rows = page.getRecords();
            if (rows == null || rows.isEmpty()) {
                break;
            }
            Map<Long, String> nicknames = loadNicknames(rows);
            for (CoForumPost post : rows) {
                if (post == null || StringUtils.isBlank(post.getId())) {
                    continue;
                }
                String catName = StringUtils.defaultIfBlank(post.getCategoryName(),
                        catNames.getOrDefault(post.getCategoryId(), ""));
                String nickname = StringUtils.defaultIfBlank(post.getNickname(),
                        nicknames.getOrDefault(post.getUserId(), ""));
                searchSyncProducer.sendSave(SearchSyncMessages.forum(
                        post.getId(), post.getTitle(), post.getContent(), nickname, catName, post.getStatus()));
                total++;
            }
            if (pageNo >= page.getPages()) {
                break;
            }
            pageNo++;
        }
        log.info("广场全量同步 ES 完成，投递 {} 条", total);
        return Result.OK("已投递 " + total + " 条广场帖到搜索同步队列");
    }

    private Map<String, String> loadCategoryNames() {
        Map<String, String> names = new HashMap<>();
        for (CoForumCategory cat : categoryService.list()) {
            names.put(cat.getId(), cat.getName());
        }
        return names;
    }

    private Map<Long, String> loadNicknames(List<CoForumPost> rows) {
        Map<Long, String> map = new HashMap<>();
        Set<Long> ids = new HashSet<>();
        for (CoForumPost row : rows) {
            if (row.getUserId() != null) {
                ids.add(row.getUserId());
            }
        }
        if (ids.isEmpty()) {
            return map;
        }
        for (FdUser user : userService.listByIds(ids)) {
            map.put(user.getId(), StringUtils.defaultIfBlank(user.getNickname(), user.getUsername()));
        }
        return map;
    }
}
