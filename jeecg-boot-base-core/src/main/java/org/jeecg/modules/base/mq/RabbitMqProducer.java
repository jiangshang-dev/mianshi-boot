package org.jeecg.modules.base.mq;

import com.alibaba.fastjson.JSON;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.boot.starter.rabbitmq.client.RabbitMqClient;
import org.jeecg.boot.starter.rabbitmq.exchange.DelayExchangeBuilder;
import org.jeecg.common.base.BaseMap;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 生产消息
 */
@Slf4j
@Component("contentAuditProducer")
public class RabbitMqProducer implements MqProducer {

    @Resource
    private RabbitMqClient rabbitMqClient;
    @Resource
    private RabbitAdmin rabbitAdmin;

    @PostConstruct
    public void initQueue() {
        DirectExchange exchange = new DirectExchange(DelayExchangeBuilder.DELAY_EXCHANGE, true, false);
        Queue queue = new Queue(MessageEntity.QUEUE, true);
        rabbitAdmin.declareExchange(exchange);
        rabbitAdmin.declareQueue(queue);
        rabbitAdmin.declareBinding(BindingBuilder.bind(queue).to(exchange).with(MessageEntity.QUEUE));
    }

    @Override
    public void producer(MessageEntity.MessageType type, String key) {
        this.producer(type, key, null);
    }

    @Override
    public void producer(MessageEntity.MessageType type, String key, String data) {
        this.producer(new MessageEntity(type, key, data));
    }

    private void producer(MessageEntity message) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    send(message);
                }
            });
            return;
        }
        send(message);
    }

    private void send(MessageEntity message) {
        BaseMap map = new BaseMap();
        map.put("payload", JSON.toJSONString(message));
        rabbitMqClient.sendMessage(MessageEntity.QUEUE, map);
        log.info("{}，Message sent successfully！", message);
    }
}
