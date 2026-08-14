package org.jeecg.modules.docs.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.jeecg.modules.docs.dto.CdCreateNodeDTO;
import org.jeecg.modules.docs.dto.CdSaveContentDTO;
import org.jeecg.modules.docs.entity.CdNode;
import org.jeecg.modules.docs.entity.CdSpace;
import org.jeecg.modules.docs.mongo.CdDocContent;

import java.util.List;

/**
 * 云文档核心业务：空间、节点、正文、收藏、最近。
 */
public interface ICdDocsService {

    CdSpace mineSpace(String userId, String nickname);

    CdNode createNode(String userId, String nickname, String avatar, CdCreateNodeDTO dto);

    IPage<CdNode> listNodes(String userId, String tab, String spaceId, String parentId, Integer pageNo, Integer pageSize);

    List<CdNode> tree(String userId, String spaceId);

    CdNode rename(String userId, String nodeId, String title);

    void deleteNode(String userId, String nodeId);

    void favorite(String userId, String nodeId, boolean add);

    CdDocContent getContent(String userId, String nodeId);

    CdDocContent saveContent(String userId, String nodeId, CdSaveContentDTO dto);

    void touchRecent(String userId, String nodeId);
}
