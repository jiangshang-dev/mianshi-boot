package org.jeecg.modules.search.mq;

import com.alibaba.fastjson.JSON;
import com.rabbitmq.client.Channel;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.boot.starter.rabbitmq.core.BaseRabbiMqHandler;
import org.jeecg.boot.starter.rabbitmq.listenter.MqListener;
import org.jeecg.common.annotation.RabbitComponent;
import org.jeecg.common.base.BaseMap;
import org.jeecg.modules.search.dto.SearchSyncMessage;
import org.jeecg.modules.search.service.AppSearchService;
import org.springframework.amqp.rabbit.annotation.RabbitHandler;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;

/**
 * 全局搜索索引同步消费者：接收 CRUD 消息并更新 ES
 * （风格对齐 Jeecg ContentAuditMqConsumer）
 */
@Slf4j
@RabbitListener(queues = SearchSyncMessage.QUEUE)
@RabbitComponent(value = "searchSyncMqConsumer")
public class SearchSyncMqConsumer extends BaseRabbiMqHandler<BaseMap> {

    /** 索引读写服务 */
    @Resource
    private AppSearchService appSearchService;

    /**
     * 消费队列消息
     */
    @RabbitHandler
    public void onMessage(BaseMap baseMap, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        // 走 Jeecg BaseRabbiMqHandler 统一 ack/重试封装
        super.onMessage(baseMap, deliveryTag, channel, new MqListener<BaseMap>() {
            @Override
            public void handler(BaseMap map, Channel channel) {
                // 空消息忽略
                if (map == null) {
                    return;
                }
                // 取出 JSON payload
                String payload = map.get("payload");
                log.info("收到搜索同步消息：{}", payload);
                try {
                    // 反序列化为 SearchSyncMessage
                    SearchSyncMessage message = JSON.parseObject(payload, SearchSyncMessage.class);
                    // 写入 / 删除 ES
                    appSearchService.applySync(message);
                } catch (Exception e) {
                    log.error("搜索同步消息消费异常：{}", payload, e);
                    // 抛出以触发 Jeecg 重试/拒绝策略
                    throw e;
                }
            }
        });
    }
}
