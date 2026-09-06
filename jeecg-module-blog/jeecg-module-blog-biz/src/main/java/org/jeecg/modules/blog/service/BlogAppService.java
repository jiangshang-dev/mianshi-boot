package org.jeecg.modules.blog.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.blog.entity.CoBlogArticle;
import org.jeecg.modules.blog.entity.CoBlogCategory;
import org.jeecg.modules.blog.entity.CoBlogFavorite;
import org.jeecg.modules.blog.entity.CoBlogLike;
import org.jeecg.modules.blog.entity.CoBlogRead;
import org.jeecg.modules.blog.mapper.CoBlogArticleMapper;
import org.jeecg.modules.blog.mapper.CoBlogReadMapper;
import org.jeecg.modules.blog.util.BlogIds;
import org.jeecg.modules.blog.vo.BlogArticleDetailVo;
import org.jeecg.modules.blog.vo.BlogArticleListVo;
import org.jeecg.modules.blog.vo.BlogCategoryVo;
import org.jeecg.modules.blog.vo.BlogSettingVo;
import org.jeecg.modules.blog.vo.BlogToggleVo;
import org.jeecg.modules.mall.api.PointsFacade;
import org.jeecg.modules.member.api.AiQuotaFacade;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlogAppService {

    private final BlogSettingService settingService;
    private final CoBlogCategoryService categoryService;
    private final CoBlogArticleService articleService;
    private final CoBlogArticleMapper articleMapper;
    private final CoBlogLikeService likeService;
    private final CoBlogFavoriteService favoriteService;
    private final CoBlogReadService readService;
    private final CoBlogReadMapper readMapper;
    private final IFdUserService userService;
    private final ObjectProvider<PointsFacade> pointsFacade;
    private final ObjectProvider<AiQuotaFacade> quotaFacade;

    public List<BlogCategoryVo> categories() {
        settingService.assertEnabled();
        List<CoBlogCategory> rows = categoryService.lambdaQuery()
                .eq(CoBlogCategory::getStatus, 1)
                .orderByAsc(CoBlogCategory::getSortNo)
                .list();
        List<BlogCategoryVo> list = new ArrayList<>();
        for (CoBlogCategory row : rows) {
            BlogCategoryVo vo = new BlogCategoryVo();
            vo.setId(row.getId());
            vo.setName(row.getName());
            vo.setIcon(row.getIcon());
            list.add(vo);
        }
        return list;
    }

    public IPage<BlogArticleListVo> articles(String categoryId, String q, Integer pageNo, Integer pageSize) {
        settingService.assertEnabled();
        int no = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 50);
        LambdaQueryWrapper<CoBlogArticle> qw = new LambdaQueryWrapper<CoBlogArticle>()
                .eq(CoBlogArticle::getStatus, 1);
        if ("recommend".equals(categoryId)) {
            qw.eq(CoBlogArticle::getRecommend, 1);
        } else if (StringUtils.isNotBlank(categoryId)) {
            qw.eq(CoBlogArticle::getCategoryId, categoryId);
        }
        if (StringUtils.isNotBlank(q)) {
            qw.like(CoBlogArticle::getTitle, q.trim());
        }
        qw.orderByDesc(CoBlogArticle::getSortNo)
                .orderByDesc(CoBlogArticle::getPublishTime)
                .orderByDesc(CoBlogArticle::getCreateTime);
        IPage<CoBlogArticle> page = articleService.page(new Page<>(no, size), qw);
        Map<String, String> names = categoryNames();
        Page<BlogArticleListVo> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<BlogArticleListVo> records = new ArrayList<>();
        for (CoBlogArticle row : page.getRecords()) {
            records.add(toListVo(row, names));
        }
        out.setRecords(records);
        return out;
    }

    @Transactional(rollbackFor = Exception.class)
    public BlogArticleDetailVo detail(String id, String authorization) {
        settingService.assertEnabled();
        CoBlogArticle article = articleService.getById(id);
        if (article == null || article.getStatus() == null || article.getStatus() != 1) {
            throw new JeecgBootException("文章不存在");
        }
        FdUser user = optionalUser(authorization);
        int awarded = 0;
        if (user != null) {
            awarded = recordRead(article, user);
        } else {
            articleMapper.incView(article.getId());
        }
        article = articleService.getById(id);
        boolean member = isActiveMember(user);
        boolean gateOn = isMemberGateOn();
        boolean vipOnly = article.getVipOnly() != null && article.getVipOnly() == 1;
        boolean locked = gateOn && vipOnly && !member;
        BlogArticleDetailVo vo = new BlogArticleDetailVo();
        vo.setId(article.getId());
        vo.setCategoryId(article.getCategoryId());
        CoBlogCategory cat = categoryService.getById(article.getCategoryId());
        vo.setCategoryName(cat == null ? "" : cat.getName());
        vo.setTitle(article.getTitle());
        vo.setSummary(article.getSummary());
        vo.setCoverUrl(article.getCoverUrl());
        vo.setAuthorName(article.getAuthorName());
        vo.setVipOnly(vipOnly);
        vo.setVipLocked(locked);
        vo.setContent(locked ? preview(article) : StringUtils.defaultString(article.getContent()));
        vo.setViewCount(nvl(article.getViewCount()));
        vo.setLikeCount(nvl(article.getLikeCount()));
        vo.setCommentCount(nvl(article.getCommentCount()));
        vo.setFavoriteCount(nvl(article.getFavoriteCount()));
        vo.setPublishTime(article.getPublishTime() != null ? article.getPublishTime() : article.getCreateTime());
        vo.setReadPoints(awarded);
        vo.setIpAddress(StringUtils.defaultString(article.getIpAddress()));
        if (user != null) {
            vo.setLiked(likeService.lambdaQuery()
                    .eq(CoBlogLike::getArticleId, article.getId())
                    .eq(CoBlogLike::getUserId, user.getId())
                    .count() > 0);
            vo.setFavored(favoriteService.lambdaQuery()
                    .eq(CoBlogFavorite::getArticleId, article.getId())
                    .eq(CoBlogFavorite::getUserId, user.getId())
                    .count() > 0);
        }
        log.info("专栏详情 id={} user={} locked={} awarded={}", id, user == null ? 0 : user.getId(), locked, awarded);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public BlogToggleVo toggleLike(String id, String authorization) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        CoBlogArticle article = mustOnSale(id);
        CoBlogLike existing = likeService.lambdaQuery()
                .eq(CoBlogLike::getArticleId, id)
                .eq(CoBlogLike::getUserId, user.getId())
                .one();
        boolean on;
        if (existing == null) {
            CoBlogLike row = new CoBlogLike();
            row.setId(BlogIds.snowflake());
            row.setCreateTime(new Date());
            row.setArticleId(id);
            row.setUserId(user.getId());
            likeService.save(row);
            articleMapper.addLike(id, 1);
            on = true;
        } else {
            likeService.removeById(existing.getId());
            articleMapper.addLike(id, -1);
            on = false;
        }
        article = articleService.getById(id);
        BlogToggleVo vo = new BlogToggleVo();
        vo.setOn(on);
        vo.setCount(nvl(article == null ? null : article.getLikeCount()));
        log.info("专栏点赞 article={} user={} on={}", id, user.getId(), on);
        return vo;
    }

    @Transactional(rollbackFor = Exception.class)
    public BlogToggleVo toggleFavorite(String id, String authorization) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        CoBlogArticle article = mustOnSale(id);
        CoBlogFavorite existing = favoriteService.lambdaQuery()
                .eq(CoBlogFavorite::getArticleId, id)
                .eq(CoBlogFavorite::getUserId, user.getId())
                .one();
        boolean on;
        if (existing == null) {
            CoBlogFavorite row = new CoBlogFavorite();
            row.setId(BlogIds.snowflake());
            row.setCreateTime(new Date());
            row.setArticleId(id);
            row.setUserId(user.getId());
            row.setTitle(article.getTitle());
            favoriteService.save(row);
            articleMapper.addFavorite(id, 1);
            on = true;
        } else {
            favoriteService.removeById(existing.getId());
            articleMapper.addFavorite(id, -1);
            on = false;
        }
        article = articleService.getById(id);
        BlogToggleVo vo = new BlogToggleVo();
        vo.setOn(on);
        vo.setCount(nvl(article == null ? null : article.getFavoriteCount()));
        log.info("专栏收藏 article={} user={} on={}", id, user.getId(), on);
        return vo;
    }

    public List<BlogArticleListVo> listFavorites(String authorization) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        List<CoBlogFavorite> rows = favoriteService.lambdaQuery()
                .eq(CoBlogFavorite::getUserId, user.getId())
                .orderByDesc(CoBlogFavorite::getCreateTime)
                .list();
        List<BlogArticleListVo> list = new ArrayList<>();
        if (rows.isEmpty()) {
            return list;
        }
        List<String> ids = new ArrayList<>();
        for (CoBlogFavorite row : rows) {
            if (StringUtils.isNotBlank(row.getArticleId())) {
                ids.add(row.getArticleId());
            }
        }
        if (ids.isEmpty()) {
            return list;
        }
        List<CoBlogArticle> articles = articleService.listByIds(ids);
        Map<String, CoBlogArticle> articleMap = new HashMap<>();
        for (CoBlogArticle article : articles) {
            articleMap.put(article.getId(), article);
        }
        Map<String, String> names = categoryNames();
        for (CoBlogFavorite row : rows) {
            CoBlogArticle article = articleMap.get(row.getArticleId());
            if (article == null || article.getStatus() == null || article.getStatus() != 1) {
                continue;
            }
            list.add(toListVo(article, names));
        }
        log.info("专栏收藏列表 user={} size={}", user.getId(), list.size());
        return list;
    }

    private int recordRead(CoBlogArticle article, FdUser user) {
        CoBlogRead existing = readService.lambdaQuery()
                .eq(CoBlogRead::getArticleId, article.getId())
                .eq(CoBlogRead::getUserId, user.getId())
                .one();
        Date now = new Date();
        if (existing == null) {
            CoBlogRead row = new CoBlogRead();
            row.setId(BlogIds.snowflake());
            row.setCreateTime(now);
            row.setArticleId(article.getId());
            row.setUserId(user.getId());
            row.setRewarded(0);
            readService.save(row);
            articleMapper.incView(article.getId());
            existing = row;
        }
        if (existing.getRewarded() != null && existing.getRewarded() == 1) {
            return 0;
        }
        BlogSettingVo rules = settingService.getRules();
        if (rules.getReadPoints() <= 0) {
            return 0;
        }
        int today = readMapper.countRewardedSince(user.getId(), startOfToday());
        if (today >= rules.getReadDailyCap()) {
            return 0;
        }
        PointsFacade facade = pointsFacade.getIfAvailable();
        if (facade == null) {
            return 0;
        }
        boolean ok = facade.addOnce(user.getId(), rules.getReadPoints(), "blog_read", article.getId(), "阅读专栏");
        if (!ok) {
            return 0;
        }
        existing.setRewarded(1);
        readService.updateById(existing);
        log.info("专栏阅读积分 user={} article={} pts={}", user.getId(), article.getId(), rules.getReadPoints());
        return rules.getReadPoints();
    }

    private CoBlogArticle mustOnSale(String id) {
        CoBlogArticle article = articleService.getById(id);
        if (article == null || article.getStatus() == null || article.getStatus() != 1) {
            throw new JeecgBootException("文章不存在");
        }
        return article;
    }

    private String preview(CoBlogArticle article) {
        if (StringUtils.isNotBlank(article.getVipPreview())) {
            return article.getVipPreview();
        }
        String content = StringUtils.defaultString(article.getContent());
        int n = settingService.getRules().getVipPreviewChars();
        if (content.length() <= n) {
            return content;
        }
        return closePreviewCut(content, n);
    }

    /**
     * 按字数截断，但不要切断 Markdown / HTML 图片。
     * 截断点落在图片里时把整张图补全，App 再锁住下半截。
     */
    private static String closePreviewCut(String content, int limit) {
        if (StringUtils.isBlank(content)) {
            return "";
        }
        int cut = Math.min(Math.max(limit, 1), content.length());
        if (cut >= content.length()) {
            return content;
        }
        int imgStart = content.lastIndexOf("![", cut);
        if (imgStart >= 0) {
            int rb = content.indexOf("](", imgStart);
            if (rb > imgStart) {
                int close = content.indexOf(')', rb + 2);
                if (close < 0 || close >= cut) {
                    int end = close >= 0 ? close + 1 : findUrlEnd(content, rb + 2);
                    return content.substring(0, end);
                }
            }
        }
        int htmlStart = content.lastIndexOf("<img", cut);
        if (htmlStart >= 0) {
            int htmlEnd = content.indexOf('>', htmlStart);
            if (htmlEnd < 0 || htmlEnd >= cut) {
                int end = htmlEnd >= 0 ? htmlEnd + 1 : content.length();
                return content.substring(0, end);
            }
        }
        return content.substring(0, cut) + "\n\n…";
    }

    private static int findUrlEnd(String content, int from) {
        int i = from;
        while (i < content.length()) {
            char c = content.charAt(i);
            if (c == ')' || c == '"' || Character.isWhitespace(c)) {
                break;
            }
            i++;
        }
        return i;
    }

    private boolean isActiveMember(FdUser user) {
        if (user == null || user.getMemberStatus() == null || user.getMemberStatus() != 1) {
            return false;
        }
        Long expire = user.getMemberExpireTime();
        if (expire == null || expire <= 0) {
            return true;
        }
        return expire > System.currentTimeMillis();
    }

    private boolean isMemberGateOn() {
        AiQuotaFacade facade = quotaFacade.getIfAvailable();
        return facade == null || facade.isMemberGateOn();
    }

    private FdUser optionalUser(String authorization) {
        if (StringUtils.isBlank(authorization)) {
            return null;
        }
        try {
            return userService.requireActiveUser(authorization);
        } catch (Exception e) {
            return null;
        }
    }

    private Map<String, String> categoryNames() {
        Map<String, String> map = new HashMap<>();
        List<CoBlogCategory> rows = categoryService.list();
        for (CoBlogCategory row : rows) {
            map.put(row.getId(), row.getName());
        }
        return map;
    }

    private BlogArticleListVo toListVo(CoBlogArticle row, Map<String, String> names) {
        BlogArticleListVo vo = new BlogArticleListVo();
        vo.setId(row.getId());
        vo.setCategoryId(row.getCategoryId());
        vo.setCategoryName(names.getOrDefault(row.getCategoryId(), ""));
        vo.setTitle(row.getTitle());
        vo.setSummary(row.getSummary());
        vo.setCoverUrl(row.getCoverUrl());
        vo.setAuthorName(row.getAuthorName());
        vo.setVipOnly(row.getVipOnly() != null && row.getVipOnly() == 1);
        vo.setRecommend(row.getRecommend() != null && row.getRecommend() == 1);
        vo.setViewCount(nvl(row.getViewCount()));
        vo.setLikeCount(nvl(row.getLikeCount()));
        vo.setCommentCount(nvl(row.getCommentCount()));
        vo.setFavoriteCount(nvl(row.getFavoriteCount()));
        vo.setPublishTime(row.getPublishTime() != null ? row.getPublishTime() : row.getCreateTime());
        return vo;
    }

    private Date startOfToday() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTime();
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
