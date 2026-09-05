package org.jeecg.modules.base.mq;

public interface ContentAuditConsumer {

    void audit(MessageEntity message);
}
