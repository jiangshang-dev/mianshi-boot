package org.jeecg.modules.base.moderation;

import com.alibaba.fastjson.JSON;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class ContentAuditListener {

    private final ObjectProvider<ContentAuditHandler> handlers;

    @RabbitListener(queues = ContentAuditMessage.QUEUE)
    public void onMessage(String body) {
        if (StringUtils.isBlank(body)) {
            return;
        }
        ContentAuditMessage msg = JSON.parseObject(body, ContentAuditMessage.class);
        if (msg == null || StringUtils.isBlank(msg.getBiz()) || StringUtils.isBlank(msg.getTargetId())) {
            log.warn("内容审核消息无效 body={}", body);
            return;
        }
        for (ContentAuditHandler handler : handlers) {
            if (handler.supports(msg.getBiz())) {
                handler.audit(msg.getBiz(), msg.getTargetId());
                return;
            }
        }
        log.warn("没有审核处理器 biz={} id={}", msg.getBiz(), msg.getTargetId());
    }
}
