package org.jeecg.modules.cdsearch.es;

import org.springframework.data.elasticsearch.repository.ElasticsearchRepository;

import java.util.List;

public interface CdDocSearchRepository extends ElasticsearchRepository<CdDocSearchDoc, String> {
    List<CdDocSearchDoc> findByTitleContainingOrPlainTextContaining(String title, String plainText);
}
