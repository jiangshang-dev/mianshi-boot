package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.entity.CoAppUser;
import org.jeecg.modules.mianshi.mapper.CoAppUserMapper;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class CoAppUserService extends ServiceImpl<CoAppUserMapper, CoAppUser> {

    public static final int MEMBER_OFF = 0;
    public static final int MEMBER_ON = 1;
    public static final int MEMBER_EXPIRED = 2;
    public static final String PLAN_LIFETIME = "lifetime";

    public void applyMemberPatch(CoAppUser entity) {
        if (entity == null || entity.getMemberStatus() == null) {
            return;
        }
        if (entity.getMemberStatus() == MEMBER_ON) {
            if (StringUtils.isBlank(entity.getMemberPlanCode())) {
                entity.setMemberPlanCode(PLAN_LIFETIME);
            }
            if (PLAN_LIFETIME.equals(entity.getMemberPlanCode())
                    && (entity.getMemberExpireTime() == null || entity.getMemberExpireTime() < 0)) {
                entity.setMemberExpireTime(0L);
            }
            log.info("后台开通会员 userId={} plan={} expire={}",
                    entity.getId(), entity.getMemberPlanCode(), entity.getMemberExpireTime());
            return;
        }
        if (entity.getMemberStatus() == MEMBER_OFF) {
            entity.setMemberStatus(MEMBER_EXPIRED);
        }
        log.info("后台关闭会员 userId={} status={}", entity.getId(), entity.getMemberStatus());
    }
}
