package org.jeecg.modules.base.mq;

public interface MqProducer {

    void producer(MessageEntity.MessageType type, String key);

    void producer(MessageEntity.MessageType type, String key, String data);
}
