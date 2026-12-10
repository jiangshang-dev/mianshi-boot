package org.jeecg.modules.resource.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.resource.entity.CoNavUserSite;
import org.jeecg.modules.resource.mapper.CoNavUserSiteMapper;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

/**
 * 用户自定义导航：所有读写都限定 userId，保证用户之间互相隔离。
 */
@Service
@RequiredArgsConstructor
public class NavUserSiteService {

    private static final int MAX_PER_USER = 100;

    private final CoNavUserSiteMapper siteMapper;

    public List<CoNavUserSite> list(Long userId) {
        return siteMapper.selectList(new LambdaQueryWrapper<CoNavUserSite>()
                .eq(CoNavUserSite::getUserId, userId)
                .orderByAsc(CoNavUserSite::getSortNo)
                .orderByDesc(CoNavUserSite::getCreateTime));
    }

    public CoNavUserSite add(Long userId, CoNavUserSite req) {
        String name = requireName(req);
        String url = normalizeUrl(req);
        long count = siteMapper.selectCount(new LambdaQueryWrapper<CoNavUserSite>()
                .eq(CoNavUserSite::getUserId, userId));
        if (count >= MAX_PER_USER) {
            throw new JeecgBootException("自定义导航最多添加 " + MAX_PER_USER + " 条");
        }
        CoNavUserSite entity = new CoNavUserSite();
        entity.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        entity.setUserId(userId);
        entity.setName(name);
        entity.setUrl(url);
        entity.setIcon(StringUtils.trimToNull(req.getIcon()));
        entity.setDescription(StringUtils.abbreviate(StringUtils.trimToEmpty(req.getDescription()), 255));
        entity.setSortNo(req.getSortNo() == null ? 0 : req.getSortNo());
        entity.setCreateTime(new Date());
        entity.setUpdateTime(new Date());
        siteMapper.insert(entity);
        return entity;
    }

    public CoNavUserSite update(Long userId, String id, CoNavUserSite req) {
        String name = requireName(req);
        String url = normalizeUrl(req);
        int updated = siteMapper.update(null, new UpdateWrapper<CoNavUserSite>()
                .eq("id", id)
                .eq("user_id", userId)
                .set("name", name)
                .set("url", url)
                .set("icon", StringUtils.trimToNull(req.getIcon()))
                .set("description", StringUtils.abbreviate(StringUtils.trimToEmpty(req.getDescription()), 255))
                .set("sort_no", req.getSortNo() == null ? 0 : req.getSortNo())
                .set("update_time", new Date()));
        if (updated <= 0) {
            throw new JeecgBootException("导航不存在或无权操作");
        }
        return siteMapper.selectOne(new LambdaQueryWrapper<CoNavUserSite>()
                .eq(CoNavUserSite::getId, id)
                .eq(CoNavUserSite::getUserId, userId));
    }

    public void remove(Long userId, String id) {
        int deleted = siteMapper.delete(new LambdaQueryWrapper<CoNavUserSite>()
                .eq(CoNavUserSite::getId, id)
                .eq(CoNavUserSite::getUserId, userId));
        if (deleted <= 0) {
            throw new JeecgBootException("导航不存在或无权操作");
        }
    }

    private String requireName(CoNavUserSite req) {
        String name = StringUtils.trimToEmpty(req.getName());
        if (name.isEmpty()) {
            throw new JeecgBootException("请填写导航名称");
        }
        return StringUtils.abbreviate(name, 64);
    }

    private String normalizeUrl(CoNavUserSite req) {
        String url = StringUtils.trimToEmpty(req.getUrl());
        if (url.isEmpty()) {
            throw new JeecgBootException("请填写导航地址");
        }
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            url = "https://" + url;
        }
        if (!url.matches("^https?://[^\\s]+$")) {
            throw new JeecgBootException("导航地址格式不正确");
        }
        return StringUtils.abbreviate(url, 512);
    }
}
