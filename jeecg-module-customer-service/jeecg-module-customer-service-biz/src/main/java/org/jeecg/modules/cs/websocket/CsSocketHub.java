package org.jeecg.modules.cs.websocket;

import com.alibaba.fastjson.JSONObject;
import jakarta.websocket.Session;
import lombok.extern.slf4j.Slf4j;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 在线客服连接池：user:{appUserId} / agent:{sysUserId}
 */
@Slf4j
public final class CsSocketHub {

    private static final ConcurrentHashMap<String, Session> POOL = new ConcurrentHashMap<>();

    private CsSocketHub() {
    }

    public static String key(String role, String id) {
        return role + ":" + id;
    }

    public static void put(String role, String id, Session session) {
        POOL.put(key(role, id), session);
    }

    public static void remove(String role, String id) {
        POOL.remove(key(role, id));
    }

    public static void send(String role, String id, JSONObject payload) {
        Session session = POOL.get(key(role, id));
        if (session == null || !session.isOpen()) {
            return;
        }
        try {
            synchronized (session) {
                session.getBasicRemote().sendText(payload.toJSONString());
            }
        } catch (Exception e) {
            log.warn("客服 WS 推送失败 {} {} : {}", role, id, e.getMessage());
        }
    }

    public static void broadcastAgents(JSONObject payload) {
        for (Map.Entry<String, Session> e : POOL.entrySet()) {
            if (e.getKey().startsWith("agent:")) {
                Session session = e.getValue();
                if (session == null || !session.isOpen()) {
                    continue;
                }
                try {
                    synchronized (session) {
                        session.getBasicRemote().sendText(payload.toJSONString());
                    }
                } catch (Exception ex) {
                    log.warn("客服 WS 广播失败 {}: {}", e.getKey(), ex.getMessage());
                }
            }
        }
    }
}
