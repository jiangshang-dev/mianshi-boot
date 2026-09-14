package org.jeecg.modules.cs.service;

import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.cs.entity.CoCsMessage;
import org.jeecg.modules.cs.entity.CoCsSession;
import org.jeecg.modules.cs.mapper.CoCsMessageMapper;
import org.jeecg.modules.cs.mapper.CoCsSessionMapper;
import org.jeecg.modules.cs.util.CsIds;
import org.jeecg.modules.cs.websocket.CsSocketHub;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CsChatService extends ServiceImpl<CoCsSessionMapper, CoCsSession> {

    public static final int STATUS_QUEUE = 0;
    public static final int STATUS_ACTIVE = 1;
    public static final int STATUS_CLOSED = 2;

    private final CoCsMessageMapper messageMapper;
    private final IFdUserService userService;

    public CoCsSession mineOrCreate(String authorization, String clientSource, String clientIp, String deviceInfo) {
        FdUser user = userService.requireActiveUser(authorization);
        CoCsSession open = lambdaQuery()
                .eq(CoCsSession::getUserId, user.getId())
                .in(CoCsSession::getStatus, STATUS_QUEUE, STATUS_ACTIVE)
                .orderByDesc(CoCsSession::getUpdateTime)
                .last("limit 1")
                .one();
        if (open != null) {
            touchClientMeta(open, clientSource, clientIp, deviceInfo);
            return open;
        }
        Date now = new Date();
        CoCsSession session = new CoCsSession();
        session.setId(CsIds.snowflake());
        session.setCreateTime(now);
        session.setUpdateTime(now);
        session.setUserId(user.getId());
        session.setUserNickname(StringUtils.defaultIfBlank(user.getNickname(), user.getUsername()));
        session.setUserAvatar(user.getAvatar());
        session.setClientSource(StringUtils.defaultIfBlank(clientSource, "pc"));
        session.setClientIp(StringUtils.left(StringUtils.trimToEmpty(clientIp), 64));
        session.setDeviceInfo(StringUtils.left(StringUtils.trimToEmpty(deviceInfo), 120));
        session.setStatus(STATUS_QUEUE);
        session.setUnreadUser(0);
        session.setUnreadAgent(0);
        session.setLastMsg("会话已创建，请描述您的问题");
        session.setLastMsgTime(now);
        save(session);
        saveSystemMsg(session.getId(), "您好，欢迎咨询码上 Offer。客服接入后会尽快回复。");
        notifyAgentsNewSession(session);
        return session;
    }

    public List<CoCsMessage> listMessages(String sessionId, int limit) {
        int size = Math.min(Math.max(limit, 1), 200);
        return messageMapper.selectList(new LambdaQueryWrapper<CoCsMessage>()
                .eq(CoCsMessage::getSessionId, sessionId)
                .orderByAsc(CoCsMessage::getCreateTime)
                .last("limit " + size));
    }

    public IPage<CoCsSession> adminPage(Integer status, Integer pageNo, Integer pageSize) {
        Page<CoCsSession> page = new Page<>(pageNo == null ? 1 : pageNo, pageSize == null ? 20 : pageSize);
        LambdaQueryWrapper<CoCsSession> q = new LambdaQueryWrapper<CoCsSession>()
                .orderByDesc(CoCsSession::getLastMsgTime)
                .orderByDesc(CoCsSession::getUpdateTime);
        if (status != null) {
            q.eq(CoCsSession::getStatus, status);
        }
        return page(page, q);
    }

    @Transactional(rollbackFor = Exception.class)
    public CoCsMessage userSend(String authorization, String sessionId, String content,
                                String clientIp, String deviceInfo) {
        FdUser user = userService.requireActiveUser(authorization);
        CoCsSession session = mustSession(sessionId);
        touchClientMeta(session, null, clientIp, deviceInfo);
        return userSendByWs(user.getId(), sessionId, content);
    }

    @Transactional(rollbackFor = Exception.class)
    public CoCsMessage userSendByWs(Long userId, String sessionId, String content) {
        String text = StringUtils.trimToEmpty(content);
        if (StringUtils.isBlank(text)) {
            throw new JeecgBootException("消息不能为空");
        }
        if (text.length() > 2000) {
            throw new JeecgBootException("消息过长");
        }
        CoCsSession session = mustSession(sessionId);
        if (!userId.equals(session.getUserId())) {
            throw new JeecgBootException("无权发送");
        }
        if (STATUS_CLOSED == nvl(session.getStatus())) {
            throw new JeecgBootException("会话已关闭，请重新发起");
        }
        FdUser user = userService.getById(userId);
        String name = user == null ? "用户" : StringUtils.defaultIfBlank(user.getNickname(), user.getUsername());
        CoCsMessage msg = saveMsg(sessionId, "user", String.valueOf(userId), name, text);
        touchSession(session, text, true);
        pushToAgents(session, msg);
        if (StringUtils.isNotBlank(session.getAgentId())) {
            pushToAgent(session.getAgentId(), session, msg);
        }
        return msg;
    }

    @Transactional(rollbackFor = Exception.class)
    public CoCsSession claim(String sessionId, String agentId, String agentName) {
        CoCsSession session = mustSession(sessionId);
        if (STATUS_CLOSED == nvl(session.getStatus())) {
            throw new JeecgBootException("会话已关闭");
        }
        Date now = new Date();
        session.setAgentId(agentId);
        session.setAgentName(StringUtils.defaultIfBlank(agentName, "客服"));
        session.setStatus(STATUS_ACTIVE);
        session.setUpdateTime(now);
        updateById(session);
        CoCsMessage tip = saveSystemMsg(sessionId, "在线客服已接入");
        pushToUser(session, tip);
        notifyAgentsSessionUpdate(session);
        return session;
    }

    @Transactional(rollbackFor = Exception.class)
    public CoCsMessage agentSend(String sessionId, String agentId, String agentName, String content) {
        return agentSendByWs(agentId, agentName, sessionId, content);
    }

    @Transactional(rollbackFor = Exception.class)
    public CoCsMessage agentSendByWs(String agentId, String agentName, String sessionId, String content) {
        String text = StringUtils.trimToEmpty(content);
        if (StringUtils.isBlank(text)) {
            throw new JeecgBootException("消息不能为空");
        }
        CoCsSession session = mustSession(sessionId);
        if (STATUS_CLOSED == nvl(session.getStatus())) {
            throw new JeecgBootException("会话已关闭");
        }
        if (StringUtils.isBlank(session.getAgentId())) {
            session.setAgentId(agentId);
            session.setAgentName(StringUtils.defaultIfBlank(agentName, "客服"));
            session.setStatus(STATUS_ACTIVE);
        }
        CoCsMessage msg = saveMsg(sessionId, "agent", agentId,
                StringUtils.defaultIfBlank(agentName, session.getAgentName()), text);
        touchSession(session, text, false);
        pushToUser(session, msg);
        notifyAgentsSessionUpdate(session);
        return msg;
    }

    @Transactional(rollbackFor = Exception.class)
    public CoCsSession closeSession(String sessionId, String by) {
        CoCsSession session = mustSession(sessionId);
        session.setStatus(STATUS_CLOSED);
        session.setUpdateTime(new Date());
        updateById(session);
        CoCsMessage tip = saveSystemMsg(sessionId, "会话已结束");
        pushToUser(session, tip);
        notifyAgentsSessionUpdate(session);
        log.info("客服会话关闭 sessionId={} by={}", sessionId, by);
        return session;
    }

    public void markUserRead(String authorization, String sessionId) {
        FdUser user = userService.requireActiveUser(authorization);
        CoCsSession session = mustSession(sessionId);
        if (!user.getId().equals(session.getUserId())) {
            throw new JeecgBootException("无权操作");
        }
        session.setUnreadUser(0);
        session.setUpdateTime(new Date());
        updateById(session);
    }

    public void markAgentRead(String sessionId) {
        CoCsSession session = mustSession(sessionId);
        session.setUnreadAgent(0);
        session.setUpdateTime(new Date());
        updateById(session);
    }

    private CoCsSession mustSession(String sessionId) {
        CoCsSession session = getById(sessionId);
        if (session == null) {
            throw new JeecgBootException("会话不存在");
        }
        return session;
    }

    private CoCsMessage saveMsg(String sessionId, String type, String senderId, String senderName, String content) {
        CoCsMessage msg = new CoCsMessage();
        msg.setId(CsIds.snowflake());
        msg.setCreateTime(new Date());
        msg.setSessionId(sessionId);
        msg.setSenderType(type);
        msg.setSenderId(senderId);
        msg.setSenderName(senderName);
        msg.setMsgType("text");
        msg.setContent(content);
        messageMapper.insert(msg);
        return msg;
    }

    private CoCsMessage saveSystemMsg(String sessionId, String content) {
        return saveMsg(sessionId, "system", "system", "系统", content);
    }

    private void touchSession(CoCsSession session, String lastMsg, boolean fromUser) {
        Date now = new Date();
        session.setLastMsg(StringUtils.left(lastMsg, 480));
        session.setLastMsgTime(now);
        session.setUpdateTime(now);
        if (fromUser) {
            session.setUnreadAgent(nvl(session.getUnreadAgent()) + 1);
        } else {
            session.setUnreadUser(nvl(session.getUnreadUser()) + 1);
        }
        updateById(session);
    }

    private void pushToUser(CoCsSession session, CoCsMessage msg) {
        JSONObject payload = wrap("chat", session, msg);
        CsSocketHub.send("user", String.valueOf(session.getUserId()), payload);
    }

    private void pushToAgent(String agentId, CoCsSession session, CoCsMessage msg) {
        CsSocketHub.send("agent", agentId, wrap("chat", session, msg));
    }

    private void pushToAgents(CoCsSession session, CoCsMessage msg) {
        CsSocketHub.broadcastAgents(wrap("chat", session, msg));
    }

    private void notifyAgentsNewSession(CoCsSession session) {
        JSONObject payload = new JSONObject();
        payload.put("type", "session_new");
        payload.put("session", session);
        CsSocketHub.broadcastAgents(payload);
    }

    private void notifyAgentsSessionUpdate(CoCsSession session) {
        JSONObject payload = new JSONObject();
        payload.put("type", "session_update");
        payload.put("session", session);
        CsSocketHub.broadcastAgents(payload);
    }

    private JSONObject wrap(String type, CoCsSession session, CoCsMessage msg) {
        JSONObject payload = new JSONObject();
        payload.put("type", type);
        payload.put("sessionId", session.getId());
        payload.put("session", session);
        payload.put("message", msg);
        return payload;
    }

    private int nvl(Integer v) {
        return v == null ? 0 : v;
    }

    private void touchClientMeta(CoCsSession session, String clientSource, String clientIp, String deviceInfo) {
        boolean dirty = false;
        if (StringUtils.isNotBlank(clientSource) && !StringUtils.equals(clientSource, session.getClientSource())) {
            session.setClientSource(clientSource);
            dirty = true;
        }
        if (StringUtils.isNotBlank(clientIp) && !StringUtils.equals(clientIp, session.getClientIp())) {
            session.setClientIp(StringUtils.left(clientIp.trim(), 64));
            dirty = true;
        }
        if (StringUtils.isNotBlank(deviceInfo) && !StringUtils.equals(deviceInfo, session.getDeviceInfo())) {
            session.setDeviceInfo(StringUtils.left(deviceInfo.trim(), 120));
            dirty = true;
        }
        if (dirty) {
            session.setUpdateTime(new Date());
            updateById(session);
        }
    }
}
