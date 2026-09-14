package org.jeecg.modules.cs.websocket;

import com.alibaba.fastjson.JSONObject;
import jakarta.websocket.OnClose;
import jakarta.websocket.OnError;
import jakarta.websocket.OnMessage;
import jakarta.websocket.OnOpen;
import jakarta.websocket.Session;
import jakarta.websocket.server.PathParam;
import jakarta.websocket.server.ServerEndpoint;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.cs.service.CsChatService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

/**
 * 在线客服 WebSocket
 * user 端：/csSocket/user/{appUserId}
 * agent 端：/csSocket/agent/{sysUserId}
 */
@Slf4j
@Component
@ServerEndpoint("/csSocket/{role}/{clientId}")
public class CsWebSocket {

    private static CsChatService chatService;

    @Autowired
    public void setChatService(CsChatService chatService) {
        CsWebSocket.chatService = chatService;
    }

    @OnOpen
    public void onOpen(Session session, @PathParam("role") String role, @PathParam("clientId") String clientId) {
        if (!"user".equals(role) && !"agent".equals(role)) {
            try {
                session.close();
            } catch (Exception ignored) {
            }
            return;
        }
        CsSocketHub.put(role, clientId, session);
        log.info("客服 WS 连接 role={} id={} total={}", role, clientId, session.getId());
    }

    @OnClose
    public void onClose(@PathParam("role") String role, @PathParam("clientId") String clientId) {
        CsSocketHub.remove(role, clientId);
        log.info("客服 WS 断开 role={} id={}", role, clientId);
    }

    @OnError
    public void onError(Session session, Throwable error) {
        log.debug("客服 WS 异常: {}", error == null ? "" : error.getMessage());
    }

    @OnMessage
    public void onMessage(String message, @PathParam("role") String role, @PathParam("clientId") String clientId) {
        if ("ping".equalsIgnoreCase(StringUtils.trimToEmpty(message))) {
            JSONObject pong = new JSONObject();
            pong.put("type", "pong");
            CsSocketHub.send(role, clientId, pong);
            return;
        }
        if (chatService == null || StringUtils.isBlank(message)) {
            return;
        }
        try {
            JSONObject body = JSONObject.parseObject(message);
            String type = body.getString("type");
            if (!"chat".equals(type)) {
                return;
            }
            String sessionId = body.getString("sessionId");
            String content = body.getString("content");
            if (StringUtils.isBlank(sessionId) || StringUtils.isBlank(content)) {
                return;
            }
            if ("user".equals(role)) {
                chatService.userSendByWs(Long.parseLong(clientId), sessionId, content);
            } else if ("agent".equals(role)) {
                String agentName = StringUtils.defaultIfBlank(body.getString("agentName"), "客服");
                chatService.agentSendByWs(clientId, agentName, sessionId, content);
            }
        } catch (Exception e) {
            log.warn("客服 WS 消息处理失败: {}", e.getMessage());
        }
    }
}
