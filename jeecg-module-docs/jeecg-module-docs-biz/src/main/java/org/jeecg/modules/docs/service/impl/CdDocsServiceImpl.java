package org.jeecg.modules.docs.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.docs.constant.CdNodeType;
import org.jeecg.modules.docs.dto.CdCreateNodeDTO;
import org.jeecg.modules.docs.dto.CdSaveContentDTO;
import org.jeecg.modules.docs.entity.CdFavorite;
import org.jeecg.modules.docs.entity.CdNode;
import org.jeecg.modules.docs.entity.CdNodePerm;
import org.jeecg.modules.docs.entity.CdRecent;
import org.jeecg.modules.docs.entity.CdSpace;
import org.jeecg.modules.docs.mapper.CdFavoriteMapper;
import org.jeecg.modules.docs.mapper.CdNodeMapper;
import org.jeecg.modules.docs.mapper.CdNodePermMapper;
import org.jeecg.modules.docs.mapper.CdRecentMapper;
import org.jeecg.modules.docs.mapper.CdSpaceMapper;
import org.jeecg.modules.docs.mongo.CdDocContent;
import org.jeecg.modules.docs.mongo.CdDocContentRepository;
import org.jeecg.modules.docs.service.ICdDocsService;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 云文档核心实现。列表元数据走 MySQL，正文走 Mongo，最近访问热数据写 Redis。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CdDocsServiceImpl implements ICdDocsService {

    private final CdSpaceMapper spaceMapper;
    private final CdNodeMapper nodeMapper;
    private final CdNodePermMapper permMapper;
    private final CdFavoriteMapper favoriteMapper;
    private final CdRecentMapper recentMapper;
    private final CdDocContentRepository contentRepository;
    private final StringRedisTemplate redisTemplate;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CdSpace mineSpace(String userId, String nickname) {
        CdSpace space = spaceMapper.selectOne(new LambdaQueryWrapper<CdSpace>()
                .eq(CdSpace::getOwnerId, userId)
                .eq(CdSpace::getSpaceType, "personal")
                .last("LIMIT 1"));
        if (space != null) {
            return space;
        }
        space = new CdSpace();
        space.setSpaceName(StrUtil.blankToDefault(nickname, "我") + "的文档库");
        space.setSpaceType("personal");
        space.setOwnerId(userId);
        space.setStatus(1);
        space.setSortNo(0);
        space.setCreateBy(userId);
        space.setCreateTime(new Date());
        spaceMapper.insert(space);
        return space;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CdNode createNode(String userId, String nickname, String avatar, CdCreateNodeDTO dto) {
        CdSpace space = mineSpace(userId, nickname);
        String spaceId = StrUtil.blankToDefault(dto.getSpaceId(), space.getId());
        String parentId = StrUtil.blankToDefault(dto.getParentId(), "0");
        String type = dto.getNodeType();
        String title = StrUtil.blankToDefault(dto.getTitle(), defaultTitle(type));

        CdNode node = new CdNode();
        node.setSpaceId(spaceId);
        node.setParentId(parentId);
        node.setNodeType(type);
        node.setTitle(title);
        node.setOwnerId(userId);
        node.setOwnerName(nickname);
        node.setOwnerAvatar(avatar);
        node.setRevision(0L);
        node.setWordCount(0);
        node.setIsStar(0);
        node.setIsExternal(0);
        node.setSortNo(0);
        node.setStatus(1);
        node.setCreateBy(userId);
        node.setCreateTime(new Date());
        nodeMapper.insert(node);

        CdNodePerm perm = new CdNodePerm();
        perm.setNodeId(node.getId());
        perm.setPrincipalType("user");
        perm.setPrincipalId(userId);
        perm.setPermRole("owner");
        perm.setCreateBy(userId);
        perm.setCreateTime(new Date());
        permMapper.insert(perm);

        if (!CdNodeType.FOLDER.equals(type)) {
            CdDocContent content = emptyContent(node);
            contentRepository.save(content);
        }
        log.info("创建节点 type={} id={} user={}", type, node.getId(), userId);
        return node;
    }

    @Override
    public IPage<CdNode> listNodes(String userId, String tab, String spaceId, String parentId,
                                   Integer pageNo, Integer pageSize) {
        Page<CdNode> page = new Page<>(pageNo == null ? 1 : pageNo, pageSize == null ? 20 : pageSize);
        String t = StrUtil.blankToDefault(tab, "recent");
        if ("favorite".equals(t)) {
            List<String> ids = favoriteMapper.selectList(new LambdaQueryWrapper<CdFavorite>()
                            .eq(CdFavorite::getUserId, userId)
                            .orderByAsc(CdFavorite::getSortNo)
                            .orderByDesc(CdFavorite::getCreateTime))
                    .stream().map(CdFavorite::getNodeId).collect(Collectors.toList());
            if (ids.isEmpty()) {
                return page;
            }
            return nodeMapper.selectPage(page, new LambdaQueryWrapper<CdNode>()
                    .in(CdNode::getId, ids)
                    .eq(CdNode::getStatus, 1)
                    .orderByDesc(CdNode::getUpdateTime));
        }
        if ("owned".equals(t)) {
            return nodeMapper.selectPage(page, new LambdaQueryWrapper<CdNode>()
                    .eq(CdNode::getOwnerId, userId)
                    .eq(CdNode::getStatus, 1)
                    .ne(CdNode::getNodeType, CdNodeType.FOLDER)
                    .orderByDesc(CdNode::getUpdateTime));
        }
        if ("shared".equals(t)) {
            Set<String> nodeIds = permMapper.selectList(new LambdaQueryWrapper<CdNodePerm>()
                            .eq(CdNodePerm::getPrincipalId, userId)
                            .ne(CdNodePerm::getPermRole, "owner"))
                    .stream().map(CdNodePerm::getNodeId).collect(Collectors.toSet());
            if (nodeIds.isEmpty()) {
                return page;
            }
            return nodeMapper.selectPage(page, new LambdaQueryWrapper<CdNode>()
                    .in(CdNode::getId, nodeIds)
                    .eq(CdNode::getStatus, 1)
                    .orderByDesc(CdNode::getUpdateTime));
        }
        if ("folder".equals(t)) {
            String sid = spaceId;
            if (StrUtil.isBlank(sid)) {
                CdSpace space = mineSpace(userId, null);
                sid = space.getId();
            }
            return nodeMapper.selectPage(page, new LambdaQueryWrapper<CdNode>()
                    .eq(CdNode::getSpaceId, sid)
                    .eq(CdNode::getParentId, StrUtil.blankToDefault(parentId, "0"))
                    .eq(CdNode::getStatus, 1)
                    .orderByAsc(CdNode::getNodeType)
                    .orderByDesc(CdNode::getUpdateTime));
        }
        // recent
        List<String> recentIds = recentMapper.selectList(new LambdaQueryWrapper<CdRecent>()
                        .eq(CdRecent::getUserId, userId)
                        .orderByDesc(CdRecent::getOpenTime)
                        .last("LIMIT 200"))
                .stream().map(CdRecent::getNodeId).collect(Collectors.toList());
        if (recentIds.isEmpty()) {
            return nodeMapper.selectPage(page, new LambdaQueryWrapper<CdNode>()
                    .eq(CdNode::getOwnerId, userId)
                    .eq(CdNode::getStatus, 1)
                    .ne(CdNode::getNodeType, CdNodeType.FOLDER)
                    .orderByDesc(CdNode::getUpdateTime));
        }
        return nodeMapper.selectPage(page, new LambdaQueryWrapper<CdNode>()
                .in(CdNode::getId, recentIds)
                .eq(CdNode::getStatus, 1)
                .orderByDesc(CdNode::getLastOpenTime));
    }

    @Override
    public List<CdNode> tree(String userId, String spaceId) {
        CdSpace space = mineSpace(userId, null);
        String sid = StrUtil.blankToDefault(spaceId, space.getId());
        return nodeMapper.selectList(new LambdaQueryWrapper<CdNode>()
                .eq(CdNode::getSpaceId, sid)
                .eq(CdNode::getStatus, 1)
                .orderByAsc(CdNode::getSortNo)
                .orderByDesc(CdNode::getCreateTime));
    }

    @Override
    public CdNode rename(String userId, String nodeId, String title) {
        CdNode node = mustOwn(userId, nodeId);
        node.setTitle(title);
        node.setUpdateBy(userId);
        node.setUpdateTime(new Date());
        nodeMapper.updateById(node);
        return node;
    }

    @Override
    public void deleteNode(String userId, String nodeId) {
        CdNode node = mustOwn(userId, nodeId);
        node.setStatus(2);
        node.setDeleteBy(userId);
        node.setDeleteTime(new Date());
        nodeMapper.updateById(node);
        nodeMapper.deleteById(nodeId);
    }

    @Override
    public void favorite(String userId, String nodeId, boolean add) {
        mustExist(nodeId);
        CdFavorite old = favoriteMapper.selectOne(new LambdaQueryWrapper<CdFavorite>()
                .eq(CdFavorite::getUserId, userId)
                .eq(CdFavorite::getNodeId, nodeId)
                .last("LIMIT 1"));
        if (add && old == null) {
            CdFavorite fav = new CdFavorite();
            fav.setUserId(userId);
            fav.setNodeId(nodeId);
            fav.setSortNo(0);
            fav.setCreateTime(new Date());
            favoriteMapper.insert(fav);
        } else if (!add && old != null) {
            favoriteMapper.deleteById(old.getId());
        }
    }

    @Override
    public CdDocContent getContent(String userId, String nodeId) {
        CdNode node = mustReadable(userId, nodeId);
        touchRecent(userId, nodeId);
        return contentRepository.findById(node.getId()).orElseGet(() -> {
            CdDocContent c = emptyContent(node);
            return contentRepository.save(c);
        });
    }

    @Override
    public CdDocContent saveContent(String userId, String nodeId, CdSaveContentDTO dto) {
        CdNode node = mustOwn(userId, nodeId);
        long newRev = (node.getRevision() == null ? 0 : node.getRevision()) + 1;
        if (dto.getRevision() != null && !dto.getRevision().equals(node.getRevision())) {
            throw new JeecgBootException("文档已被他人更新，请刷新后重试");
        }
        CdDocContent content = contentRepository.findById(nodeId).orElseGet(() -> emptyContent(node));
        content.setId(nodeId);
        content.setNodeId(nodeId);
        content.setRevision(newRev);
        if (dto.getTitle() != null) {
            content.setTitle(dto.getTitle());
            node.setTitle(dto.getTitle());
        }
        content.setMarkdown(dto.getMarkdown());
        content.setPlainText(dto.getPlainText());
        if (dto.getContent() != null) {
            content.setContent(dto.getContent());
        }
        content.setUpdateBy(userId);
        content.setUpdateTime(new Date());
        contentRepository.save(content);

        node.setRevision(newRev);
        if (StrUtil.isNotBlank(dto.getPlainText())) {
            node.setWordCount(dto.getPlainText().length());
        }
        node.setUpdateBy(userId);
        node.setUpdateTime(new Date());
        nodeMapper.updateById(node);
        redisTemplate.opsForValue().set("cd:rev:" + nodeId, String.valueOf(newRev), 1, TimeUnit.DAYS);
        return content;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void touchRecent(String userId, String nodeId) {
        Date now = new Date();
        CdRecent recent = recentMapper.selectOne(new LambdaQueryWrapper<CdRecent>()
                .eq(CdRecent::getUserId, userId)
                .eq(CdRecent::getNodeId, nodeId)
                .last("LIMIT 1"));
        if (recent == null) {
            recent = new CdRecent();
            recent.setUserId(userId);
            recent.setNodeId(nodeId);
            recent.setOpenTime(now);
            recent.setOpenCount(1);
            recentMapper.insert(recent);
        } else {
            recent.setOpenTime(now);
            recent.setOpenCount((recent.getOpenCount() == null ? 0 : recent.getOpenCount()) + 1);
            recentMapper.updateById(recent);
        }
        CdNode node = nodeMapper.selectById(nodeId);
        if (node != null) {
            node.setLastOpenTime(now);
            nodeMapper.updateById(node);
        }
        redisTemplate.opsForZSet().add("cd:recent:" + userId, nodeId, now.getTime());
    }

    private CdNode mustOwn(String userId, String nodeId) {
        CdNode node = mustExist(nodeId);
        if (!userId.equals(node.getOwnerId())) {
            throw new JeecgBootException("无权限");
        }
        return node;
    }

    private CdNode mustReadable(String userId, String nodeId) {
        CdNode node = mustExist(nodeId);
        if (userId.equals(node.getOwnerId())) {
            return node;
        }
        Long cnt = permMapper.selectCount(new LambdaQueryWrapper<CdNodePerm>()
                .eq(CdNodePerm::getNodeId, nodeId)
                .eq(CdNodePerm::getPrincipalId, userId));
        if (cnt == null || cnt == 0) {
            throw new JeecgBootException("无权限查看");
        }
        return node;
    }

    private CdNode mustExist(String nodeId) {
        CdNode node = nodeMapper.selectById(nodeId);
        if (node == null) {
            throw new JeecgBootException("文档不存在");
        }
        return node;
    }

    private String defaultTitle(String type) {
        if (CdNodeType.FOLDER.equals(type)) {
            return "未命名文件夹";
        }
        if (CdNodeType.BITABLE.equals(type)) {
            return "未命名多维表格";
        }
        if (CdNodeType.SHEET.equals(type)) {
            return "未命名表格";
        }
        if (CdNodeType.SLIDES.equals(type)) {
            return "未命名幻灯片";
        }
        return "未命名文档";
    }

    private CdDocContent emptyContent(CdNode node) {
        CdDocContent c = new CdDocContent();
        c.setId(node.getId());
        c.setNodeId(node.getId());
        c.setRevision(0L);
        c.setTitle(node.getTitle());
        c.setDocType(node.getNodeType());
        Map<String, Object> doc = new HashMap<>();
        doc.put("type", "doc");
        doc.put("content", List.of(Map.of("type", "paragraph")));
        c.setContent(doc);
        c.setMarkdown("");
        c.setPlainText("");
        c.setUpdateTime(new Date());
        return c;
    }
}
