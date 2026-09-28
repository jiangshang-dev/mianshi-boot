package org.jeecg.modules.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.ai.entity.CoAiChatMessage;
import org.jeecg.modules.ai.entity.CoAiChatSession;
import org.jeecg.modules.ai.mapper.CoAiChatMessageMapper;
import org.jeecg.modules.ai.mapper.CoAiChatSessionMapper;
import org.jeecg.modules.ai.vo.AiMessageAppVo;
import org.jeecg.modules.ai.vo.AiSessionAppVo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class CoAiHistoryService {

    public static final String SCENE_INTERVIEW = "interview";
    public static final String SCENE_CHAT = "chat";
    public static final String SCENE_LISTEN = "listen";

    private final CoAiChatSessionMapper sessionMapper;
    private final CoAiChatMessageMapper messageMapper;

    public List<AiSessionAppVo> listSessions(String userId, String scene) {
        if (StringUtils.isBlank(userId)) {
            return List.of();
        }
        LambdaQueryWrapper<CoAiChatSession> qw = new LambdaQueryWrapper<CoAiChatSession>()
                .eq(CoAiChatSession::getUserId, userId)
                .orderByDesc(CoAiChatSession::getUpdateTime)
                .orderByDesc(CoAiChatSession::getCreateTime);
        if (SCENE_INTERVIEW.equals(scene)) {
            qw.eq(CoAiChatSession::getQuestionId, SCENE_INTERVIEW);
        } else if (SCENE_LISTEN.equals(scene)) {
            qw.eq(CoAiChatSession::getQuestionId, SCENE_LISTEN);
        } else if (SCENE_CHAT.equals(scene)) {
            qw.notIn(CoAiChatSession::getQuestionId, SCENE_INTERVIEW, SCENE_LISTEN);
        }
        List<CoAiChatSession> rows = sessionMapper.selectList(qw);
        List<AiSessionAppVo> list = new ArrayList<>();
        for (CoAiChatSession row : rows) {
            list.add(toSessionVo(row));
        }
        return list;
    }

    public List<AiMessageAppVo> listMessages(String userId, String sessionId) {
        if (StringUtils.isBlank(sessionId)) {
            return List.of();
        }
        CoAiChatSession session = sessionMapper.selectById(sessionId);
        if (session == null) {
            return List.of();
        }
        if (StringUtils.isNotBlank(userId) && !userId.equals(session.getUserId())) {
            return List.of();
        }
        List<CoAiChatMessage> rows = messageMapper.selectList(new LambdaQueryWrapper<CoAiChatMessage>()
                .eq(CoAiChatMessage::getSessionId, sessionId)
                .orderByAsc(CoAiChatMessage::getCreateTime)
                .orderByAsc(CoAiChatMessage::getId));
        List<AiMessageAppVo> list = new ArrayList<>();
        for (CoAiChatMessage row : rows) {
            AiMessageAppVo vo = new AiMessageAppVo();
            vo.setId(row.getId());
            vo.setRole(row.getRole());
            vo.setContent(row.getContent());
            vo.setIpAddress(row.getIpAddress());
            vo.setUserDevice(row.getUserDevice());
            vo.setCreateTime(row.getCreateTime());
            list.add(vo);
        }
        return list;
    }

    public static String sceneOf(String questionId) {
        if (SCENE_INTERVIEW.equals(questionId)) {
            return SCENE_INTERVIEW;
        }
        if (SCENE_LISTEN.equals(questionId)) {
            return SCENE_LISTEN;
        }
        return SCENE_CHAT;
    }

    public static String sceneLabel(String questionId) {
        if (SCENE_INTERVIEW.equals(questionId)) {
            return "AI面试";
        }
        if (SCENE_LISTEN.equals(questionId)) {
            return "AI辅助面试";
        }
        return "AI问答";
    }

    private static AiSessionAppVo toSessionVo(CoAiChatSession row) {
        AiSessionAppVo vo = new AiSessionAppVo();
        vo.setId(row.getId());
        vo.setQuestionId(row.getQuestionId());
        vo.setQuestionTitle(row.getQuestionTitle());
        vo.setScene(sceneOf(row.getQuestionId()));
        vo.setCreateTime(row.getCreateTime());
        vo.setUpdateTime(row.getUpdateTime());
        return vo;
    }
}
