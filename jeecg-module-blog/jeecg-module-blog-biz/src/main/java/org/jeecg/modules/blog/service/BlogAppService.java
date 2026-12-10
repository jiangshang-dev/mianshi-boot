package org.jeecg.modules.blog.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.blog.entity.CoBlogArticle;
import org.jeecg.modules.blog.entity.CoBlogCategory;
import org.jeecg.modules.blog.entity.CoBlogFavorite;
import org.jeecg.modules.blog.entity.CoBlogLike;
import org.jeecg.modules.blog.entity.CoBlogRead;
import org.jeecg.modules.blog.entity.CoBlogUnlock;
import org.jeecg.modules.blog.dto.BlogSubmitDTO;
import org.jeecg.modules.blog.mapper.CoBlogArticleMapper;
import org.jeecg.modules.blog.mapper.CoBlogReadMapper;
import org.jeecg.modules.blog.mapper.CoBlogUnlockMapper;
import org.jeecg.modules.blog.vo.BlogArticleDetailVo;
import org.jeecg.modules.blog.vo.BlogArticleListVo;
import org.jeecg.modules.blog.vo.BlogCategoryVo;
import org.jeecg.modules.blog.vo.BlogSettingVo;
import org.jeecg.modules.blog.vo.BlogToggleVo;
import org.jeecg.modules.mall.api.PointsFacade;
import org.jeecg.modules.space.api.SpaceMemberFacade;
import org.jeecg.modules.member.api.AiQuotaFacade;
import org.jeecg.modules.search.dto.SearchSyncMessage;
import org.jeecg.modules.search.mq.SearchSyncProducer;
import org.jeecg.modules.search.util.SearchSyncMessages;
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

import org.jeecg.modules.resource.api.PanLinkFacade;

import static org.jeecg.common.constant.RedisConstant.ARTICLE_DETAIL;

@Slf4j
@Service
@RequiredArgsConstructor
public class BlogAppService {

    private final RedisUtil redisUtil;
    private final BlogSettingService settingService;
    private final CoBlogCategoryService categoryService;
    private final CoBlogArticleService articleService;
    private final CoBlogArticleMapper articleMapper;
    private final CoBlogLikeService likeService;
    private final CoBlogFavoriteService favoriteService;
    private final CoBlogReadService readService;
    private final CoBlogReadMapper readMapper;
    private final CoBlogUnlockMapper unlockMapper;
    private final IFdUserService userService;
    private final PointsFacade pointsFacade;
    private final SpaceMemberFacade spaceMemberFacade;
    private final ObjectProvider<AiQuotaFacade> quotaFacade;
    /** 专栏投稿/删除后同步搜索索引 */
    private final SearchSyncProducer searchSyncProducer;
    private final PanLinkFacade panLinkFacade;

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
        if (article==null) {
            throw new JeecgBootException("文章不存在");
        }
        boolean member = isActiveMember(user);
        boolean gateOn = isMemberGateOn();
        String accessType = StringUtils.defaultIfBlank(article.getAccessType(),
                article.getVipOnly() != null && article.getVipOnly() == 1 ? "PLATFORM_VIP" : "FREE");
        boolean platformVip = "PLATFORM_VIP".equals(accessType);
        boolean spaceVip = "SPACE_VIP".equals(accessType);
        boolean vipOnly = platformVip || spaceVip
                || (article.getVipOnly() != null && article.getVipOnly() == 1);
        int payPoints = article.getPayPoints() == null ? 0 : article.getPayPoints();
        boolean paid = "PAID".equals(accessType) && payPoints > 0;
        boolean isAuthor = user != null && article.getAuthorUserId() != null && article.getAuthorUserId().equals(user.getId());
        boolean unlocked = !paid || isAuthor || hasUnlock(user, article.getId());
        boolean spaceMember = !spaceVip || (user != null
                && spaceMemberFacade.isActiveMemberOfOwner(user.getId(), article.getAuthorUserId())
                && spacePlanAllowed(article, user));
        boolean memberLocked = gateOn && !isAuthor && ((platformVip && !member) || (spaceVip && !spaceMember));
        boolean spaceVipLocked = gateOn && spaceVip && !spaceMember && !isAuthor;
        boolean payLocked = paid && !unlocked;
        boolean locked = memberLocked || payLocked;
        BlogArticleDetailVo vo = new BlogArticleDetailVo();
        vo.setId(article.getId());
        vo.setCategoryId(article.getCategoryId());
        CoBlogCategory cat = categoryService.getById(article.getCategoryId());
        vo.setCategoryName(cat == null ? "" : cat.getName());
        vo.setTitle(article.getTitle());
        vo.setSummary(article.getSummary());
        vo.setCoverUrl(article.getCoverUrl());
        vo.setAuthorName(article.getAuthorName());
        vo.setAuthorUserId(article.getAuthorUserId() == null ? null : String.valueOf(article.getAuthorUserId()));
        vo.setStatus(article.getStatus());
        vo.setRejectReason(article.getRejectReason());
        vo.setAccessType(accessType);
        vo.setPayPoints(payPoints);
        vo.setPayLocked(payLocked);
        vo.setUnlocked(!paid || unlocked);
        vo.setVipOnly(vipOnly);
        vo.setVipLocked(memberLocked);
        vo.setSpaceVipLocked(spaceVipLocked);
        vo.setSpacePlanIds(StringUtils.defaultString(article.getSpacePlanIds()));
        vo.setContent(locked ? preview(article) : StringUtils.defaultString(article.getContent()));
        vo.setViewCount(nvl(article.getViewCount()));
        vo.setLikeCount(nvl(article.getLikeCount()));
        vo.setCommentCount(nvl(article.getCommentCount()));
        vo.setFavoriteCount(nvl(article.getFavoriteCount()));
        vo.setPublishTime(article.getPublishTime() != null ? article.getPublishTime() : article.getCreateTime());
        vo.setReadPoints(awarded);
        vo.setIpAddress(StringUtils.defaultString(article.getIpAddress()));
        vo.setPanLinks(panLinkFacade.list("BLOG", article.getId()));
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
        // 更新redis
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
            row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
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
            row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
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

    @Transactional(rollbackFor = Exception.class)
    public BlogArticleDetailVo submit(String authorization, BlogSubmitDTO dto, String ip) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        if (dto == null) {
            throw new JeecgBootException("请填写专栏内容");
        }
        String title = StringUtils.trimToEmpty(dto.getTitle());
        String content = StringUtils.defaultString(dto.getContent());
        if (title.isEmpty()) {
            throw new JeecgBootException("请填写标题");
        }
        if (title.length() > 80) {
            throw new JeecgBootException("标题请控制在 80 字以内");
        }
        if (StringUtils.isBlank(dto.getCategoryId())) {
            throw new JeecgBootException("请选择分类");
        }
        if (categoryService.getById(dto.getCategoryId()) == null) {
            throw new JeecgBootException("分类不存在");
        }
        if (content.trim().length() < 20) {
            throw new JeecgBootException("正文太短，请至少写 20 字");
        }
        Date now = new Date();
        CoBlogArticle article;
        boolean isAdd = StringUtils.isBlank(dto.getId());
        if (isAdd) {
            article = new CoBlogArticle();
            article.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            article.setCreateTime(now);
            article.setViewCount(0);
            article.setLikeCount(0);
            article.setCommentCount(0);
            article.setFavoriteCount(0);
            article.setRecommend(0);
            article.setVipOnly(0);
            article.setSortNo(0);
            article.setAuthorUserId(user.getId());
        } else {
            article = articleService.getById(dto.getId());
            if (article == null || article.getAuthorUserId() == null || !user.getId().equals(article.getAuthorUserId())) {
                throw new JeecgBootException("只能编辑自己的专栏");
            }
            if (article.getStatus() != null && article.getStatus() == 1) {
                throw new JeecgBootException("已上架专栏请联系管理员修改");
            }
        }
        article.setCategoryId(dto.getCategoryId());
        article.setTitle(title);
        article.setSummary(StringUtils.abbreviate(StringUtils.defaultIfBlank(dto.getSummary(), title), 200));
        article.setCoverUrl(StringUtils.trimToEmpty(dto.getCoverUrl()));
        article.setContent(content);
        String accessType = StringUtils.defaultIfBlank(dto.getAccessType(), "FREE");
        if (!"FREE".equals(accessType) && !"PLATFORM_VIP".equals(accessType)
                && !"SPACE_VIP".equals(accessType) && !"PAID".equals(accessType)) {
            accessType = "FREE";
        }
        int payPoints = dto.getPayPoints() == null ? 0 : Math.max(0, dto.getPayPoints());
        if ("PAID".equals(accessType)) {
            if (payPoints <= 0) {
                throw new JeecgBootException("请设置付费阅读所需积分");
            }
        } else {
            payPoints = 0;
        }
        article.setAccessType(accessType);
        article.setPayPoints(payPoints);
        article.setVipOnly(("PLATFORM_VIP".equals(accessType) || "SPACE_VIP".equals(accessType)) ? 1 : 0);
        article.setSpacePlanIds("SPACE_VIP".equals(accessType) ? sanitizePlanIds(dto.getSpacePlanIds()) : "");
        article.setAuthorName(resolveAuthorName(user));
        article.setStatus(0);
        article.setRejectReason(null);
        article.setPublishTime(null);
        article.setIpAddress(ip);
        article.setUpdateTime(now);
        article.setUpdateBy(String.valueOf(user.getId()));
        if (isAdd) {
            article.setCreateBy(String.valueOf(user.getId()));
            articleService.save(article);
        } else {
            articleService.updateById(article);
        }
        panLinkFacade.save("BLOG", article.getId(), spaceMemberFacade.spaceIdOfOwner(user.getId()),
                user.getId(), dto.getPanLinks());
        redisUtil.del(ARTICLE_DETAIL + article.getId());
        // 用户投稿：status=0 待审，同步后消费端不会入可搜索引
        publishBlogSearch(article);
        log.info("用户投稿专栏 id={} user={} status=pending", article.getId(), user.getId());
        return toOwnerDetail(article);
    }

    /** 积分付费解锁专栏。 */
    @Transactional(rollbackFor = Exception.class)
    public BlogArticleDetailVo unlock(String id, String authorization) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        CoBlogArticle article = mustOnSale(id);
        String accessType = StringUtils.defaultIfBlank(article.getAccessType(), "FREE");
        int payPoints = article.getPayPoints() == null ? 0 : article.getPayPoints();
        if (!"PAID".equals(accessType) || payPoints <= 0) {
            throw new JeecgBootException("该专栏无需付费解锁");
        }
        boolean isAuthor = article.getAuthorUserId() != null && article.getAuthorUserId().equals(user.getId());
        if (!isAuthor && !hasUnlock(user, id)) {
            pointsFacade.deduct(user.getId(), payPoints, "blog_unlock", id, "解锁专栏");
            CoBlogUnlock row = new CoBlogUnlock();
            row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            row.setArticleId(id);
            row.setUserId(user.getId());
            row.setPayPoints(payPoints);
            row.setCreateTime(new Date());
            unlockMapper.insert(row);
            log.info("专栏积分解锁 user={} article={} points={}", user.getId(), id, payPoints);
        }
        return detail(id, authorization);
    }

    private boolean hasUnlock(FdUser user, String articleId) {
        if (user == null || StringUtils.isBlank(articleId)) {
            return false;
        }
        return unlockMapper.selectCount(new LambdaQueryWrapper<CoBlogUnlock>()
                .eq(CoBlogUnlock::getArticleId, articleId)
                .eq(CoBlogUnlock::getUserId, user.getId())) > 0;
    }

    public IPage<BlogArticleListVo> mine(String authorization, Integer pageNo, Integer pageSize) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        int no = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int size = pageSize == null || pageSize < 1 ? 10 : Math.min(pageSize, 50);
        IPage<CoBlogArticle> page = articleService.lambdaQuery()
                .eq(CoBlogArticle::getAuthorUserId, user.getId())
                .orderByDesc(CoBlogArticle::getCreateTime)
                .page(new Page<>(no, size));
        Map<String, String> names = categoryNames();
        Page<BlogArticleListVo> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        List<BlogArticleListVo> records = new ArrayList<>();
        for (CoBlogArticle row : page.getRecords()) {
            records.add(toListVo(row, names));
        }
        out.setRecords(records);
        return out;
    }

    public BlogArticleDetailVo mineDetail(String authorization, String id) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        CoBlogArticle article = articleService.getById(id);
        if (article == null || article.getAuthorUserId() == null || !user.getId().equals(article.getAuthorUserId())) {
            throw new JeecgBootException("文章不存在");
        }
        return toOwnerDetail(article);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteOwn(String authorization, String id) {
        settingService.assertEnabled();
        FdUser user = userService.requireActiveUser(authorization);
        CoBlogArticle article = articleService.getById(id);
        if (article == null || article.getAuthorUserId() == null || !user.getId().equals(article.getAuthorUserId())) {
            throw new JeecgBootException("只能删除自己的专栏");
        }
        if (article.getStatus() != null && article.getStatus() == 1) {
            throw new JeecgBootException("已上架专栏请联系管理员删除");
        }
        articleService.removeById(id);
        // 用户删草稿：从搜索索引删除
        searchSyncProducer.sendDelete(SearchSyncMessage.TYPE_BLOG, id);
        log.info("用户删除专栏草稿 id={} user={}", id, user.getId());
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
            row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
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
        try {
            boolean ok = pointsFacade.addOnce(user.getId(), rules.getReadPoints(), "blog_read", article.getId(), "阅读专栏");
            if (!ok) {
                log.info("专栏阅读积分已发过或未入账 user={} article={}", user.getId(), article.getId());
                return 0;
            }
        } catch (Exception e) {
            log.warn("专栏阅读积分失败 user={} article={}: {}", user.getId(), article.getId(), e.getMessage());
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

    /** 空间会员内容：空的套餐限制表示该博主任意套餐可读 */
    private boolean spacePlanAllowed(CoBlogArticle article, FdUser user) {
        String allowed = StringUtils.trimToEmpty(article.getSpacePlanIds());
        if (allowed.isEmpty()) {
            return true;
        }
        String planId = spaceMemberFacade.activePlanIdOfOwner(user.getId(), article.getAuthorUserId());
        if (StringUtils.isBlank(planId)) {
            return false;
        }
        for (String item : allowed.split(",")) {
            if (planId.equals(item.trim())) {
                return true;
            }
        }
        return false;
    }

    private String sanitizePlanIds(String raw) {
        if (StringUtils.isBlank(raw)) {
            return "";
        }
        StringBuilder builder = new StringBuilder();
        int count = 0;
        for (String item : raw.split(",")) {
            String id = StringUtils.trimToEmpty(item);
            if (id.isEmpty() || id.length() > 32 || builder.indexOf(id) >= 0) {
                continue;
            }
            if (count > 0) {
                builder.append(',');
            }
            builder.append(id);
            if (++count >= 20) {
                break;
            }
        }
        return StringUtils.abbreviate(builder.toString(), 500);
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
        vo.setAuthorUserId(row.getAuthorUserId() == null ? null : String.valueOf(row.getAuthorUserId()));
        vo.setStatus(row.getStatus());
        vo.setRejectReason(row.getRejectReason());
        vo.setVipOnly(row.getVipOnly() != null && row.getVipOnly() == 1);
        vo.setAccessType(StringUtils.defaultIfBlank(row.getAccessType(), "FREE"));
        vo.setPayPoints(nvl(row.getPayPoints()));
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

    private String resolveAuthorName(FdUser user) {
        if (user == null) {
            return "码上 Offer";
        }
        if (StringUtils.isNotBlank(user.getNickname())) {
            return user.getNickname();
        }
        if (StringUtils.isNotBlank(user.getUsername())) {
            return user.getUsername();
        }
        return "用户" + user.getId();
    }

    private BlogArticleDetailVo toOwnerDetail(CoBlogArticle article) {
        Map<String, String> names = categoryNames();
        BlogArticleDetailVo vo = new BlogArticleDetailVo();
        vo.setId(article.getId());
        vo.setCategoryId(article.getCategoryId());
        vo.setCategoryName(names.getOrDefault(article.getCategoryId(), ""));
        vo.setTitle(article.getTitle());
        vo.setSummary(article.getSummary());
        vo.setCoverUrl(article.getCoverUrl());
        vo.setContent(StringUtils.defaultString(article.getContent()));
        vo.setAuthorName(article.getAuthorName());
        vo.setAuthorUserId(article.getAuthorUserId() == null ? null : String.valueOf(article.getAuthorUserId()));
        vo.setStatus(article.getStatus());
        vo.setRejectReason(article.getRejectReason());
        vo.setVipOnly(article.getVipOnly() != null && article.getVipOnly() == 1);
        vo.setAccessType(StringUtils.defaultIfBlank(article.getAccessType(), "FREE"));
        vo.setPayPoints(nvl(article.getPayPoints()));
        vo.setSpacePlanIds(StringUtils.defaultString(article.getSpacePlanIds()));
        vo.setUnlocked(true);
        vo.setVipLocked(false);
        vo.setViewCount(nvl(article.getViewCount()));
        vo.setLikeCount(nvl(article.getLikeCount()));
        vo.setCommentCount(nvl(article.getCommentCount()));
        vo.setFavoriteCount(nvl(article.getFavoriteCount()));
        vo.setPublishTime(article.getPublishTime() != null ? article.getPublishTime() : article.getCreateTime());
        vo.setIpAddress(StringUtils.defaultString(article.getIpAddress()));
        vo.setPanLinks(panLinkFacade.list("BLOG", article.getId()));
        return vo;
    }

    /**
     * 专栏写入/更新搜索索引 MQ
     */
    private void publishBlogSearch(CoBlogArticle article) {
        if (article == null || StringUtils.isBlank(article.getId())) {
            return;
        }
        String catName = "";
        if (StringUtils.isNotBlank(article.getCategoryId())) {
            CoBlogCategory cat = categoryService.getById(article.getCategoryId());
            catName = cat != null ? cat.getName() : "";
        }
        searchSyncProducer.sendSave(SearchSyncMessages.blog(
                article.getId(), article.getTitle(), article.getSummary(), article.getAuthorName(),
                catName, article.getCoverUrl(), article.getStatus()));
    }
}
