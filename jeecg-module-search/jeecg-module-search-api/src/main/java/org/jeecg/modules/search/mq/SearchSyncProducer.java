package org.jeecg.modules.search.mq;

import com.alibaba.fastjson.JSON;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.boot.starter.rabbitmq.client.RabbitMqClient;
import org.jeecg.boot.starter.rabbitmq.exchange.DelayExchangeBuilder;
import org.jeecg.common.base.BaseMap;
import org.jeecg.modules.search.dto.SearchSyncMessage;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * 全局搜索索引同步生产者：题目/图书/专栏/广场增删改后调用，投递到 MQ
 * （优先复用 Jeecg Boot RabbitMqClient 组件）
 */
@Slf4j
@Component("searchSyncProducer")
public class SearchSyncProducer {

    /** Jeecg 封装的 RabbitMQ 客户端 */
    @Resource
    private RabbitMqClient rabbitMqClient;

    /** 用于声明交换机与队列 */
    @Resource
    private RabbitAdmin rabbitAdmin;

    /**
     * 应用启动时声明搜索同步队列，并绑定到 Jeecg 默认 DirectExchange
     */
    @PostConstruct
    public void initQueue() {
        // 使用 Jeecg 内置延时/直连交换机常量，与内容审核队列同一套交换机
        DirectExchange exchange = new DirectExchange(DelayExchangeBuilder.DELAY_EXCHANGE, true, false);
        // 持久化队列：co.app.search.sync
        Queue queue = new Queue(SearchSyncMessage.QUEUE, true);
        // 声明交换机
        rabbitAdmin.declareExchange(exchange);
        // 声明队列
        rabbitAdmin.declareQueue(queue);
        // routingKey 与队列同名
        rabbitAdmin.declareBinding(BindingBuilder.bind(queue).to(exchange).with(SearchSyncMessage.QUEUE));
        log.info("搜索索引同步队列已声明：{}", SearchSyncMessage.QUEUE);
    }

    /**
     * 发送 SAVE：把可检索字段写入消息体，供消费端 upsert 到 ES
     */
    public void sendSave(SearchSyncMessage message) {
        // 空消息直接忽略，避免脏数据入队
        if (message == null || StringUtils.isBlank(message.getId()) || StringUtils.isBlank(message.getBizType())) {
            return;
        }
        // 固定动作类型
        message.setAction(SearchSyncMessage.ACTION_SAVE);
        // 统一拼装全文检索字段
        message.setSearchText(buildSearchText(message));
        // 投递（事务内则 afterCommit）
        dispatch(message);
    }

    /**
     * 发送 DELETE：仅需 bizType + id
     */
    public void sendDelete(String bizType, String id) {
        // 参数不全则不发
        if (StringUtils.isBlank(bizType) || StringUtils.isBlank(id)) {
            return;
        }
        // 组装删除消息
        SearchSyncMessage message = new SearchSyncMessage();
        message.setAction(SearchSyncMessage.ACTION_DELETE);
        message.setBizType(bizType);
        message.setId(id);
        // 投递
        dispatch(message);
    }

    /**
     * 事务提交后再发，避免库未落盘消费端读不到（与内容审核 Producer 同一策略）
     */
    private void dispatch(SearchSyncMessage message) {
        // 当前线程在事务中：注册 afterCommit 回调
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    // 事务成功后再真正发 MQ
                    doSend(message);
                }
            });
            return;
        }
        // 无事务：立即发送
        doSend(message);
    }

    /**
     * 真正调用 Jeecg RabbitMqClient 发送
     */
    private void doSend(SearchSyncMessage message) {
        // BaseMap 是 Jeecg 约定的消息载体
        BaseMap map = new BaseMap();
        // payload 内存完整 JSON，消费端再反序列化
        map.put("payload", JSON.toJSONString(message));
        // 按队列名发送
        rabbitMqClient.sendMessage(SearchSyncMessage.QUEUE, map);
        // 打日志便于排查同步是否发出
        log.info("搜索同步消息已发送 action={} type={} id={}", message.getAction(), message.getBizType(), message.getId());
    }

    /**
     * 拼装 ES 全文检索字段
     */
    private static String buildSearchText(SearchSyncMessage message) {
        // 用空格拼接各可检索字段
        StringBuilder sb = new StringBuilder();
        append(sb, message.getTitle());
        append(sb, message.getSummary());
        append(sb, message.getCategoryName());
        append(sb, message.getAuthorName());
        append(sb, message.getTags());
        return sb.toString().trim();
    }

    /**
     * 非空字段追加到 StringBuilder
     */
    private static void append(StringBuilder sb, String part) {
        // 空串跳过
        if (StringUtils.isBlank(part)) {
            return;
        }
        // 字段之间空格分隔
        if (sb.length() > 0) {
            sb.append(' ');
        }
        sb.append(part.trim());
    }
}
