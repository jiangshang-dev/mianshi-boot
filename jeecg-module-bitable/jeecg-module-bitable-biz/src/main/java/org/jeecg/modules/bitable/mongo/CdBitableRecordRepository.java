package org.jeecg.modules.bitable.mongo;

import org.springframework.data.mongodb.repository.MongoRepository;

import java.util.List;

public interface CdBitableRecordRepository extends MongoRepository<CdBitableRecord, String> {
    List<CdBitableRecord> findByTableIdAndDelFlagOrderBySortNoAsc(String tableId, Integer delFlag);
}
