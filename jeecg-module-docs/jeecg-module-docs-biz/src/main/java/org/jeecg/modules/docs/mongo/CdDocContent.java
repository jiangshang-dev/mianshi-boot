package org.jeecg.modules.docs.mongo;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Date;
import java.util.Map;

/**
 * 文档正文（TipTap JSON）。主键与 nodeId 相同，便于按文档直取。
 */
@Data
@Document(collection = "cd_doc_content")
public class CdDocContent {
    @Id
    private String id;
    @Indexed
    private String nodeId;
    private Long revision;
    private String title;
    private String docType;
    /** TipTap/ProseMirror doc JSON */
    private Map<String, Object> content;
    private String markdown;
    private String plainText;
    private String updateBy;
    private Date updateTime;
}
