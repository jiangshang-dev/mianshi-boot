package org.jeecg.modules.cdsearch.service.impl;

import cn.hutool.core.util.StrUtil;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.cdsearch.es.CdDocSearchDoc;
import org.jeecg.modules.cdsearch.es.CdDocSearchRepository;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.Date;
import java.util.List;

/**
 * 文档检索：标题/正文进 ES。RAG 向量写入可在此扩展 dense_vector 索引。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CdSearchServiceImpl {

    private final CdDocSearchRepository repository;

    public void index(String nodeId, String spaceId, String ownerId, String nodeType,
                      String title, String plainText) {
        CdDocSearchDoc doc = new CdDocSearchDoc();
        doc.setNodeId(nodeId);
        doc.setSpaceId(spaceId);
        doc.setOwnerId(ownerId);
        doc.setNodeType(nodeType);
        doc.setTitle(title);
        doc.setPlainText(plainText);
        doc.setUpdateTime(new Date());
        repository.save(doc);
        log.debug("indexed node {}", nodeId);
    }

    public List<CdDocSearchDoc> search(String keyword) {
        if (StrUtil.isBlank(keyword)) {
            return Collections.emptyList();
        }
        return repository.findByTitleContainingOrPlainTextContaining(keyword, keyword);
    }
}
