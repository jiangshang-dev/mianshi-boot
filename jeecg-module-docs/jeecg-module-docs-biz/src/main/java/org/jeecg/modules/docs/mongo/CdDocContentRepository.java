package org.jeecg.modules.docs.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;

public interface CdDocContentRepository extends MongoRepository<CdDocContent, String> {
}
