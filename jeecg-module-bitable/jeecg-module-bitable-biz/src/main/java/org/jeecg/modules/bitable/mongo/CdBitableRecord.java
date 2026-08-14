package org.jeecg.modules.bitable.mongo;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.Map;

@Data
@Document(collection = "cd_bitable_record")
public class CdBitableRecord {
    @Id
    private String id;
    @Indexed
    private String appId;
    @Indexed
    private String tableId;
    private Map<String, Object> fields;
    private Integer sortNo;
    private String createBy;
    private Date createTime;
    private Date updateTime;
    private Integer delFlag;
}
