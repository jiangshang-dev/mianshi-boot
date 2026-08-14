package org.jeecg.modules.cdsearch.es;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;

import java.util.Date;

@Data
@Document(indexName = "cd_doc_search")
public class CdDocSearchDoc {
    @Id
    private String nodeId;
    @Field(type = FieldType.Keyword)
    private String spaceId;
    @Field(type = FieldType.Keyword)
    private String ownerId;
    @Field(type = FieldType.Keyword)
    private String nodeType;
    @Field(type = FieldType.Text)
    private String title;
    @Field(type = FieldType.Text)
    private String plainText;
    @Field(type = FieldType.Date)
    private Date updateTime;
}
