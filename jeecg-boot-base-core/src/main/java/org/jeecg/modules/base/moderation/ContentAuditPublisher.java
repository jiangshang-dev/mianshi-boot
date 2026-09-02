package org.jeecg.modules.base.moderation;

import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Slf4j
@EnableRabbit
@Configuration
@RequiredArgsConstructor
public class ContentAuditPublisher {

    private final RabbitTemplate rabbitTemplate;

    @Bean
    public Queue contentAuditQueue() {
        return new Queue(ContentAuditMessage.QUEUE, true);
    }

    public void submit(String biz, String targetId) {
        ContentAuditMessage msg = new ContentAuditMessage();
        msg.setBiz(biz);
        msg.setTargetId(targetId);
        rabbitTemplate.convertAndSend(ContentAuditMessage.QUEUE, JSON.toJSONString(msg));
        log.info("内容审核入队 biz={} id={}", biz, targetId);
    }
}
