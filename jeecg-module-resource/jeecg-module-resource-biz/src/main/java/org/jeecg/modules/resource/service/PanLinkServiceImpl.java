package org.jeecg.modules.resource.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.resource.api.PanLinkFacade;
import org.jeecg.modules.resource.api.model.PanLinkAdminView;
import org.jeecg.modules.resource.api.model.PanLinkDTO;
import org.jeecg.modules.resource.api.model.PanLinkUnlockView;
import org.jeecg.modules.resource.api.model.PanLinkView;
import org.jeecg.modules.resource.entity.CoContentResource;
import org.jeecg.modules.resource.entity.CoResource;
import org.jeecg.modules.resource.mapper.CoContentResourceMapper;
import org.jeecg.modules.resource.mapper.CoResourceMapper;
import org.jeecg.modules.resource.util.PanCrypto;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 内容网盘链接：资源表 + 内容关联表，地址与提取码只存密文。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PanLinkServiceImpl implements PanLinkFacade {

    private static final int MAX_LINKS = 5;
    private static final Set<String> PAN_TYPES = Set.of("BAIDU", "QUARK", "ALIYUN", "OTHER");
    private static final Set<String> ACCESS_TYPES = Set.of("FREE", "PLATFORM_VIP", "SPACE_VIP");

    private final CoResourceMapper resourceMapper;
    private final CoContentResourceMapper relMapper;
    private final JdbcTemplate jdbcTemplate;
    private final PanCrypto panCrypto;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void save(String contentType, String contentId, String spaceId, Long userId, List<PanLinkDTO> links) {
        if (links == null) {
            return;
        }
        if (StringUtils.isBlank(contentType) || StringUtils.isBlank(contentId) || userId == null) {
            throw new JeecgBootException("网盘链接参数不完整");
        }
        if (links.size() > MAX_LINKS) {
            throw new JeecgBootException("最多配置 " + MAX_LINKS + " 个网盘链接");
        }
        List<String> oldIds = new ArrayList<>();
        List<CoContentResource> rels = relMapper.selectList(new LambdaQueryWrapper<CoContentResource>()
                .eq(CoContentResource::getContentType, contentType)
                .eq(CoContentResource::getContentId, contentId));
        for (CoContentResource rel : rels) {
            oldIds.add(rel.getResourceId());
        }
        if (!rels.isEmpty()) {
            relMapper.delete(new LambdaQueryWrapper<CoContentResource>()
                    .eq(CoContentResource::getContentType, contentType)
                    .eq(CoContentResource::getContentId, contentId));
        }
        if (!oldIds.isEmpty()) {
            resourceMapper.deleteBatchIds(oldIds);
        }

        Date now = new Date();
        for (PanLinkDTO dto : links) {
            if (dto == null) {
                continue;
            }
            String url = StringUtils.trimToEmpty(dto.getUrl());
            if (url.isEmpty()) {
                continue;
            }
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                throw new JeecgBootException("网盘链接必须以 http 或 https 开头");
            }
            if (url.length() > 1000) {
                throw new JeecgBootException("网盘链接过长");
            }
            String panType = StringUtils.upperCase(StringUtils.defaultIfBlank(dto.getPanType(), "OTHER"));
            if (!PAN_TYPES.contains(panType)) {
                panType = "OTHER";
            }
            String accessType = StringUtils.upperCase(StringUtils.defaultIfBlank(dto.getAccessType(), "FREE"));
            if (!ACCESS_TYPES.contains(accessType)) {
                throw new JeecgBootException("网盘链接权限仅支持免费、平台会员、空间会员");
            }
            CoResource resource = new CoResource();
            resource.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            resource.setSpaceId(resolveSpaceId(spaceId, userId));
            resource.setUserId(userId);
            resource.setTitle(StringUtils.abbreviate(url, 200));
            resource.setResourceType("PAN");
            resource.setPanType(panType);
            resource.setPanUrlCipher(panCrypto.encrypt(url));
            resource.setPanCodeCipher(panCrypto.encrypt(StringUtils.trimToEmpty(dto.getCode())));
            resource.setAccessType(accessType);
            resource.setAuditStatus("APPROVED");
            resource.setAuditVersion(0);
            resource.setStatus(1);
            resource.setViewCount(0);
            resource.setGrantCount(0);
            resource.setCreateTime(now);
            resource.setUpdateTime(now);
            resourceMapper.insert(resource);

            CoContentResource rel = new CoContentResource();
            rel.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            rel.setContentType(contentType);
            rel.setContentId(contentId);
            rel.setResourceId(resource.getId());
            rel.setIsPrimary(0);
            rel.setSortNo(0);
            rel.setCreateTime(now);
            relMapper.insert(rel);
        }
        log.info("内容网盘链接已保存 contentType={} contentId={} count={}", contentType, contentId, links.size());
    }

    @Override
    public List<PanLinkView> list(String contentType, String contentId) {
        List<PanLinkView> out = new ArrayList<>();
        if (StringUtils.isBlank(contentType) || StringUtils.isBlank(contentId)) {
            return out;
        }
        List<CoContentResource> rels = relMapper.selectList(new LambdaQueryWrapper<CoContentResource>()
                .eq(CoContentResource::getContentType, contentType)
                .eq(CoContentResource::getContentId, contentId)
                .orderByAsc(CoContentResource::getSortNo));
        if (rels.isEmpty()) {
            return out;
        }
        List<String> ids = new ArrayList<>();
        for (CoContentResource rel : rels) {
            ids.add(rel.getResourceId());
        }
        List<CoResource> resources = resourceMapper.selectBatchIds(ids);
        for (CoContentResource rel : rels) {
            for (CoResource resource : resources) {
                if (rel.getResourceId().equals(resource.getId()) && resource.getStatus() != null && resource.getStatus() == 1) {
                    PanLinkView view = new PanLinkView();
                    view.setResourceId(resource.getId());
                    view.setPanType(resource.getPanType());
                    view.setAccessType(resource.getAccessType());
                    out.add(view);
                }
            }
        }
        return out;
    }

    @Override
    public PanLinkUnlockView unlock(Long userId, String resourceId) {
        if (userId == null) {
            throw new JeecgBootException("请先登录");
        }
        CoResource resource = resourceMapper.selectById(resourceId);
        if (resource == null || resource.getStatus() == null || resource.getStatus() != 1) {
            throw new JeecgBootException("网盘链接不存在");
        }
        String accessType = StringUtils.defaultIfBlank(resource.getAccessType(), "FREE");
        boolean author = resource.getUserId() != null && resource.getUserId().equals(userId);
        if (!author && "PLATFORM_VIP".equals(accessType)) {
            Integer count = jdbcTemplate.queryForObject(
                    "select count(*) from co_member_record where user_id=? and (end_time is null or end_time > now())",
                    Integer.class, userId);
            if (count == null || count == 0) {
                throw new JeecgBootException("该网盘链接需要平台会员");
            }
        } else if (!author && "SPACE_VIP".equals(accessType)) {
            String spaceId = resolveSpaceId(resource.getSpaceId(), resource.getUserId());
            if (StringUtils.isBlank(spaceId)) {
                throw new JeecgBootException("该资源未绑定博主空间，暂不可解锁");
            }
            Integer count = jdbcTemplate.queryForObject(
                    "select count(*) from co_space_member where space_id=? and user_id=? and status=1 and end_time > now()",
                    Integer.class, spaceId, userId);
            if (count == null || count == 0) {
                throw new JeecgBootException("该网盘链接需要博主空间会员");
            }
        }
        PanLinkUnlockView view = new PanLinkUnlockView();
        view.setResourceId(resource.getId());
        view.setPanType(resource.getPanType());
        view.setAccessType(accessType);
        view.setUrl(panCrypto.decrypt(resource.getPanUrlCipher()));
        view.setCode(panCrypto.decrypt(resource.getPanCodeCipher()));
        jdbcTemplate.update("update co_resource set view_count = view_count + 1 where id = ?", resourceId);
        return view;
    }

    @Override
    public List<PanLinkAdminView> listWithSecret(String contentType, String contentId) {
        List<PanLinkAdminView> out = new ArrayList<>();
        if (StringUtils.isBlank(contentType) || StringUtils.isBlank(contentId)) {
            return out;
        }
        List<CoContentResource> rels = relMapper.selectList(new LambdaQueryWrapper<CoContentResource>()
                .eq(CoContentResource::getContentType, contentType)
                .eq(CoContentResource::getContentId, contentId)
                .orderByAsc(CoContentResource::getSortNo));
        for (CoContentResource rel : rels) {
            CoResource resource = resourceMapper.selectById(rel.getResourceId());
            if (resource == null) {
                continue;
            }
            PanLinkAdminView view = new PanLinkAdminView();
            view.setResourceId(resource.getId());
            view.setPanType(resource.getPanType());
            view.setAccessType(StringUtils.defaultIfBlank(resource.getAccessType(), "FREE"));
            view.setUrl(panCrypto.decrypt(resource.getPanUrlCipher()));
            view.setCode(panCrypto.decrypt(resource.getPanCodeCipher()));
            out.add(view);
        }
        return out;
    }

    /** 空间ID缺失时按资源所属博主解析，兼容历史数据 */
    private String resolveSpaceId(String spaceId, Long userId) {
        if (StringUtils.isNotBlank(spaceId)) {
            return spaceId;
        }
        if (userId == null) {
            return null;
        }
        List<String> ids = jdbcTemplate.queryForList(
                "select id from co_space where user_id = ? limit 1", String.class, userId);
        return ids.isEmpty() ? null : ids.get(0);
    }
}
