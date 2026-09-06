package org.jeecg.modules.user.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.user.dto.ContentReportSubmitDTO;
import org.jeecg.modules.user.entity.CoContentReport;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.mapper.CoContentReportMapper;
import org.jeecg.modules.user.util.UserIds;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CoContentReportService extends ServiceImpl<CoContentReportMapper, CoContentReport> {

    private static final Set<String> TARGETS = Set.of(
            CoContentReport.TYPE_FORUM_POST,
            CoContentReport.TYPE_FORUM_REPLY,
            CoContentReport.TYPE_BLOG_ARTICLE,
            CoContentReport.TYPE_BLOG_COMMENT,
            CoContentReport.TYPE_QUESTION_COMMENT
    );
    private static final Set<String> REASONS = Set.of("垃圾广告", "色情低俗", "辱骂攻击", "违法违规", "其他");

    private final IFdUserService userService;

    public void submit(String authorization, ContentReportSubmitDTO dto, String ipAddress) {
        FdUser user = userService.requireActiveUser(authorization);
        if (dto == null || StringUtils.isBlank(dto.getTargetId()) || StringUtils.isBlank(dto.getTargetType())) {
            throw new JeecgBootException("举报对象不能为空");
        }
        String targetType = dto.getTargetType().trim();
        if (!TARGETS.contains(targetType)) {
            throw new JeecgBootException("举报类型不支持");
        }
        String reason = StringUtils.trimToEmpty(dto.getReportType());
        if (!REASONS.contains(reason)) {
            throw new JeecgBootException("请选择举报原因");
        }
        String content = StringUtils.trimToEmpty(dto.getContent());
        if (content.length() > 500) {
            throw new JeecgBootException("说明不能超过500字");
        }
        String targetId = dto.getTargetId().trim();
        long pending = count(new LambdaQueryWrapper<CoContentReport>()
                .eq(CoContentReport::getUserId, user.getId())
                .eq(CoContentReport::getTargetType, targetType)
                .eq(CoContentReport::getTargetId, targetId)
                .eq(CoContentReport::getStatus, 0));
        if (pending > 0) {
            throw new JeecgBootException("该内容你已举报，请等待处理");
        }
        Date now = new Date();
        CoContentReport row = new CoContentReport();
        row.setId(UserIds.snowflake());
        row.setCreateTime(now);
        row.setUpdateTime(now);
        row.setUserId(user.getId());
        row.setTargetType(targetType);
        row.setTargetId(targetId);
        row.setTargetTitle(StringUtils.abbreviate(StringUtils.defaultString(dto.getTargetTitle()), 200));
        row.setReportType(reason);
        row.setContent(content);
        row.setIpAddress(StringUtils.trimToEmpty(ipAddress));
        row.setStatus(0);
        save(row);
        log.info("内容举报 id={} type={} target={} user={}", row.getId(), targetType, targetId, user.getId());
    }

    public void fillUsers(List<CoContentReport> rows) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        Set<Long> ids = new HashSet<>();
        for (CoContentReport row : rows) {
            if (row.getUserId() != null) {
                ids.add(row.getUserId());
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        Map<Long, FdUser> users = new HashMap<>();
        for (FdUser user : userService.listByIds(ids)) {
            users.put(user.getId(), user);
        }
        for (CoContentReport row : rows) {
            FdUser user = users.get(row.getUserId());
            if (user != null) {
                row.setUsername(StringUtils.defaultIfBlank(user.getNickname(), user.getUsername()));
            }
        }
    }
}
