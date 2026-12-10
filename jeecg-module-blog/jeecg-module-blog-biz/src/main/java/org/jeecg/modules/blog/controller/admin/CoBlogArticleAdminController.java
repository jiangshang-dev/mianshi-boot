package org.jeecg.modules.blog.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.blog.entity.CoBlogArticle;
import org.jeecg.modules.blog.entity.CoBlogCategory;
import org.jeecg.modules.blog.service.CoBlogArticleService;
import org.jeecg.modules.blog.service.CoBlogCategoryService;
import org.jeecg.common.util.IpUtils;
import org.jeecg.modules.search.dto.SearchSyncMessage;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.jeecg.common.constant.RedisConstant.ARTICLE_DETAIL;

@Slf4j
@Tag(name = "码上Offer-专栏文章")
@RestController
@RequestMapping("/mianshi/blogArticle")
public class CoBlogArticleAdminController extends JeecgController<CoBlogArticle, CoBlogArticleService> {

    @Resource
    private RedisUtil redisUtil;

    @Autowired
    private CoBlogCategoryService categoryService;

    /** 专栏增删改后发 MQ，供 ES 搜索索引消费 */
    @Autowired
    private SearchSyncProducer searchSyncProducer;

    @Autowired
    private org.jeecg.modules.resource.api.PanLinkFacade panLinkFacade;

    @Operation(summary = "专栏文章-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoBlogArticle>> list(CoBlogArticle query,
                                             @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                             @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                             HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getTitle()) && !query.getTitle().contains("*")) {
            query.setTitle("*" + query.getTitle().trim() + "*");
        }
        QueryWrapper<CoBlogArticle> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        IPage<CoBlogArticle> page = service.page(new Page<>(pageNo, pageSize), qw);
        fillCategoryNames(page.getRecords());
        return Result.OK(page);
    }

    @AutoLog(value = "专栏文章-添加")
    @Operation(summary = "专栏文章-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoBlogArticle entity, HttpServletRequest request) {
        fillDefaults(entity, true);
        entity.setIpAddress(IpUtils.getIpAddr(request));
        service.save(entity);
        // 新增后刷新缓存
        redisUtil.removeAll(ARTICLE_DETAIL + entity.getId());
        // 新增后同步搜索索引
        publishBlogSearch(entity);
        log.info("新增专栏文章 id={} title={} vip={} rec={}", entity.getId(), entity.getTitle(),
                entity.getVipOnly(), entity.getRecommend());
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "专栏文章-编辑")
    @Operation(summary = "专栏文章-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoBlogArticle entity) {
        if (StringUtils.isBlank(entity.getId())) {
            throw new JeecgBootException("缺少文章ID");
        }
        CoBlogArticle db = service.getById(entity.getId());
        if (db == null) {
            throw new JeecgBootException("文章不存在");
        }
        if (StringUtils.isBlank(entity.getTitle())) {
            applyPartialFlags(db, entity);
            service.updateById(db);
            // 局部更新也同步 ES
            publishBlogSearch(db);
            log.info("专栏文章局部更新 id={} rec={} vip={}", db.getId(), db.getRecommend(), db.getVipOnly());
            return Result.OK("更新成功!");
        }
        fillDefaults(entity, false);
        if (entity.getRecommend() == null) {
            entity.setRecommend(db.getRecommend());
        }
        if (entity.getVipOnly() == null) {
            entity.setVipOnly(db.getVipOnly());
        }
        service.updateById(entity);
        // 新增后刷新缓存
        redisUtil.removeAll(ARTICLE_DETAIL + entity.getId());
        // 完整编辑后同步搜索索引
        publishBlogSearch(service.getById(entity.getId()));
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "专栏文章-切换推荐")
    @Operation(summary = "专栏文章-切换推荐")
    @PostMapping("/toggleRecommend")
    public Result<String> toggleRecommend(@RequestParam String id, @RequestParam Integer recommend) {
        CoBlogArticle db = service.getById(id);
        if (db == null) {
            throw new JeecgBootException("文章不存在");
        }
        int rec = recommend != null && recommend == 1 ? 1 : 0;
        db.setRecommend(rec);
        db.setUpdateTime(new Date());
        service.updateById(db);
        log.info("专栏文章切换推荐 id={} rec={}", id, rec);
        return Result.OK(rec == 1 ? "已设为推荐" : "已取消推荐");
    }

    @AutoLog(value = "专栏文章-审核")
    @Operation(summary = "专栏文章-审核")
    @PostMapping("/audit")
    public Result<String> audit(@RequestParam String id,
                                @RequestParam Integer status,
                                @RequestParam(required = false) String reason) {
        CoBlogArticle db = service.getById(id);
        if (db == null) {
            throw new JeecgBootException("文章不存在");
        }
        int st = status == null ? 0 : status;
        if (st != 0 && st != 1 && st != 2) {
            throw new JeecgBootException("状态无效");
        }
        Date now = new Date();
        db.setStatus(st);
        db.setUpdateTime(now);
        if (st == 1) {
            db.setRejectReason(null);
            if (db.getPublishTime() == null) {
                db.setPublishTime(now);
            }
        } else if (st == 2) {
            db.setRejectReason(StringUtils.defaultIfBlank(reason, "未通过审核"));
            db.setPublishTime(null);
        } else {
            db.setPublishTime(null);
        }
        service.updateById(db);
        // 审核上下架：status=1 可搜，其它消费端会删索引
        publishBlogSearch(db);
        log.info("专栏文章审核 id={} status={}", id, st);
        return Result.OK(st == 1 ? "已通过并上架" : (st == 2 ? "已驳回" : "已下架"));
    }

    @AutoLog(value = "专栏文章-删除")
    @Operation(summary = "专栏文章-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        // 删除专栏：通知 ES 删文档
        searchSyncProducer.sendDelete(SearchSyncMessage.TYPE_BLOG, id);
        // 新增后刷新缓存
        redisUtil.removeAll(ARTICLE_DETAIL + id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "专栏文章-批量删除")
    @Operation(summary = "专栏文章-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        java.util.List<String> idList = Arrays.asList(ids.split(","));
        service.removeByIds(idList);
        // 批量删除逐条发 MQ
        for (String id : idList) {
            searchSyncProducer.sendDelete(SearchSyncMessage.TYPE_BLOG, id);
        }
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "专栏文章-详情")
    @GetMapping("/queryById")
    public Result<CoBlogArticle> queryById(@RequestParam String id) {
        CoBlogArticle entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        fillCategoryNames(List.of(entity));
        return Result.OK(entity);
    }

    @Operation(summary = "专栏文章-网盘链接（明文）")
    @GetMapping("/panLinks/{id}")
    public Result<java.util.List<org.jeecg.modules.resource.api.model.PanLinkAdminView>> panLinks(
            @org.springframework.web.bind.annotation.PathVariable("id") String id) {
        return Result.OK(panLinkFacade.listWithSecret("BLOG", id));
    }

    private void applyPartialFlags(CoBlogArticle db, CoBlogArticle incoming) {
        if (incoming.getRecommend() != null) {
            db.setRecommend(incoming.getRecommend() == 1 ? 1 : 0);
        }
        if (incoming.getVipOnly() != null) {
            db.setVipOnly(incoming.getVipOnly() == 1 ? 1 : 0);
        }
        db.setUpdateTime(new Date());
    }

    private void fillDefaults(CoBlogArticle entity, boolean isAdd) {
        if (isAdd && StringUtils.isBlank(entity.getId())) {
            entity.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        }
        if (StringUtils.isBlank(entity.getTitle())) {
            throw new JeecgBootException("请填写标题");
        }
        if (StringUtils.isBlank(entity.getCategoryId())) {
            throw new JeecgBootException("请选择分类");
        }
        if (categoryService.getById(entity.getCategoryId()) == null) {
            throw new JeecgBootException("分类不存在");
        }
        if (StringUtils.isBlank(entity.getAuthorName())) {
            entity.setAuthorName("码上 Offer");
        }
        if (entity.getVipOnly() == null) {
            entity.setVipOnly(0);
        }
        if (entity.getRecommend() == null) {
            entity.setRecommend(0);
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        if (entity.getSortNo() == null) {
            entity.setSortNo(0);
        }
        Date now = new Date();
        if (isAdd) {
            entity.setCreateTime(now);
            entity.setViewCount(0);
            entity.setLikeCount(0);
            entity.setCommentCount(0);
            entity.setFavoriteCount(0);
        }
        if (entity.getStatus() == 1 && entity.getPublishTime() == null) {
            entity.setPublishTime(now);
        }
        entity.setUpdateTime(now);
    }

    private void fillCategoryNames(List<CoBlogArticle> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Map<String, String> names = new HashMap<>();
        for (CoBlogCategory cat : categoryService.list()) {
            names.put(cat.getId(), cat.getName());
        }
        for (CoBlogArticle row : rows) {
            row.setCategoryName(names.getOrDefault(row.getCategoryId(), ""));
        }
    }

    /**
     * 组装专栏搜索消息并投递 MQ
     */
    private void publishBlogSearch(CoBlogArticle article) {
        // 空对象不处理
        if (article == null || StringUtils.isBlank(article.getId())) {
            return;
        }
        // 解析分类名
        String catName = article.getCategoryName();
        if (StringUtils.isBlank(catName) && StringUtils.isNotBlank(article.getCategoryId())) {
            CoBlogCategory cat = categoryService.getById(article.getCategoryId());
            catName = cat != null ? cat.getName() : "";
        }
        // 发 SAVE（status!=1 时消费端会转删除）
        searchSyncProducer.sendSave(SearchSyncMessages.blog(
                article.getId(), article.getTitle(), article.getSummary(), article.getAuthorName(),
                catName, article.getCoverUrl(), article.getStatus()));
    }
}
