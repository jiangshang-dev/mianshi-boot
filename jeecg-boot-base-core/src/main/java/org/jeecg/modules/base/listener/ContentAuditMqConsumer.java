package org.jeecg.modules.base.listener;

import com.alibaba.fastjson.JSON;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.boot.starter.rabbitmq.core.BaseRabbiMqHandler;
import org.jeecg.boot.starter.rabbitmq.listenter.MqListener;
import org.jeecg.common.annotation.RabbitComponent;
import org.jeecg.common.base.BaseMap;
import org.jeecg.modules.base.mq.ContentAuditConsumer;
import org.jeecg.modules.base.mq.MessageEntity;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;

import jakarta.annotation.Resource;

@Slf4j
@RabbitListener(queues = MessageEntity.QUEUE)
@RabbitComponent(value = "contentAuditMqConsumer")
public class ContentAuditMqConsumer extends BaseRabbiMqHandler<BaseMap> {

    @Resource
    private ContentAuditConsumer contentAuditConsumer;

    @RabbitHandler
    public void onMessage(BaseMap baseMap, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        super.onMessage(baseMap, deliveryTag, channel, new MqListener<BaseMap>() {
            @Override
            public void handler(BaseMap map, Channel channel) {
                if (map == null) {
                    return;
                }
                String payload = map.get("payload");
                log.info("收到审核消息：{}", payload);
                try {
                    MessageEntity message = JSON.parseObject(payload, MessageEntity.class);
                    consumer(message);
                } catch (Exception e) {
                    log.error("审核消息消费异常：{}", payload, e);
                    throw e;
                }
            }
        });
    }

    private void consumer(MessageEntity message) {
        if (message == null || message.getType() == null || StringUtils.isBlank(message.getKey())) {
            return;
        }
        switch (message.getType()) {
            case FORUM_POST:
            case FORUM_REPLY:
            case BLOG_COMMENT:
            case QUESTION_COMMENT:
                contentAuditConsumer.audit(message);
                break;
            default:
                throw new IllegalStateException("Unexpected value: " + message.getType());
        }
    }
}
