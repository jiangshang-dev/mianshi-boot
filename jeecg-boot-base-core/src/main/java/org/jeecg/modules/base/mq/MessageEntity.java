package org.jeecg.modules.base.mq;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MessageEntity implements Serializable {

    public static final String QUEUE = "co.content.audit";
    public static final String HINT_PENDING = "审核中，仅自己可见";

    public enum MessageType {
        FORUM_POST,
        FORUM_REPLY,
        BLOG_COMMENT,
        QUESTION_COMMENT
    }

    public MessageEntity(MessageType type, String key) {
        this(type, key, null);
    }

    public MessageEntity(MessageType type, String key, String data) {
        this.type = type;
        this.key = key;
        this.data = data;
        this.createTime = System.currentTimeMillis();
    }

    private MessageType type;
    private String key;
    private String data;
    private Long createTime;

    private static final long serialVersionUID = 1L;
}
