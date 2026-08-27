package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.mianshi.entity.CoInbox;
import org.jeecg.modules.mianshi.entity.CoInboxRead;
import org.jeecg.modules.mianshi.mapper.CoInboxMapper;
import org.jeecg.modules.mianshi.mapper.CoInboxReadMapper;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.jeecg.modules.mianshi.vo.CoInboxItemVo;
import org.jeecg.modules.mianshi.vo.CoInboxSendRequest;
import org.springframework.stereotype.Service;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class CoInboxService extends ServiceImpl<CoInboxMapper, CoInbox> {

    private final CoInboxReadMapper readMapper;

    public CoInboxService(CoInboxReadMapper readMapper) {
        this.readMapper = readMapper;
    }

    public CoInbox send(CoInboxSendRequest req, String username) {
        if (req == null || StringUtils.isBlank(req.getTitle()) || StringUtils.isBlank(req.getContent())) {
            throw new JeecgBootException("标题和内容不能为空");
        }
        String type = CoInbox.USERS.equalsIgnoreCase(req.getTargetType()) ? CoInbox.USERS : CoInbox.ALL;
        List<String> userIds = new ArrayList<>();
        if (CoInbox.USERS.equals(type)) {
            if (req.getUserIds() == null || req.getUserIds().isEmpty()) {
                throw new JeecgBootException("请选择要发送的用户");
            }
            for (String id : req.getUserIds()) {
                if (StringUtils.isNotBlank(id) && !userIds.contains(id)) {
                    userIds.add(id.trim());
                }
            }
            if (userIds.isEmpty()) {
                throw new JeecgBootException("请选择要发送的用户");
            }
        }
        Date now = new Date();
        CoInbox row = new CoInbox();
        row.setId(MianshiIds.snowflake());
        row.setTitle(req.getTitle().trim());
        row.setContent(req.getContent().trim());
        row.setTargetType(type);
        row.setTargetUserIds(userIds.isEmpty() ? "" : String.join(",", userIds));
        row.setCreateBy(username);
        row.setCreateTime(now);
        row.setUpdateTime(now);
        save(row);
        return row;
    }

    public List<CoInboxItemVo> listForUser(String userId) {
        if (StringUtils.isBlank(userId)) {
            return List.of();
        }
        List<CoInbox> all = list(new LambdaQueryWrapper<CoInbox>().orderByDesc(CoInbox::getCreateTime).last("LIMIT 200"));
        Set<String> readIds = new HashSet<>();
        List<CoInboxRead> reads = readMapper.selectList(new LambdaQueryWrapper<CoInboxRead>()
                .eq(CoInboxRead::getUserId, userId));
        for (CoInboxRead read : reads) {
            readIds.add(read.getMessageId());
        }
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        List<CoInboxItemVo> out = new ArrayList<>();
        for (CoInbox msg : all) {
            if (!visibleTo(msg, userId)) {
                continue;
            }
            CoInboxItemVo vo = new CoInboxItemVo();
            vo.setId(msg.getId());
            vo.setTitle(msg.getTitle());
            vo.setContent(msg.getContent());
            vo.setRead(readIds.contains(msg.getId()));
            vo.setTargetType(msg.getTargetType());
            vo.setCreateTime(msg.getCreateTime() == null ? "" : fmt.format(msg.getCreateTime()));
            out.add(vo);
        }
        return out;
    }

    public int unreadCount(String userId) {
        int n = 0;
        for (CoInboxItemVo item : listForUser(userId)) {
            if (!item.isRead()) {
                n++;
            }
        }
        return n;
    }

    public void markRead(String userId, String messageId) {
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(messageId)) {
            return;
        }
        Long exists = readMapper.selectCount(new LambdaQueryWrapper<CoInboxRead>()
                .eq(CoInboxRead::getUserId, userId)
                .eq(CoInboxRead::getMessageId, messageId));
        if (exists != null && exists > 0) {
            return;
        }
        CoInboxRead row = new CoInboxRead();
        row.setId(MianshiIds.snowflake());
        row.setUserId(userId);
        row.setMessageId(messageId);
        row.setReadTime(new Date());
        readMapper.insert(row);
    }

    public void markAllRead(String userId) {
        if (StringUtils.isBlank(userId)) {
            return;
        }
        for (CoInboxItemVo item : listForUser(userId)) {
            if (!item.isRead()) {
                markRead(userId, item.getId());
            }
        }
    }

    private boolean visibleTo(CoInbox msg, String userId) {
        if (CoInbox.ALL.equalsIgnoreCase(msg.getTargetType())) {
            return true;
        }
        String ids = StringUtils.defaultString(msg.getTargetUserIds());
        for (String id : ids.split(",")) {
            if (userId.equals(id.trim())) {
                return true;
            }
        }
        return false;
    }
}
