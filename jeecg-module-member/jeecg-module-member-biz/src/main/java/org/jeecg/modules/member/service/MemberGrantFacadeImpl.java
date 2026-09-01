package org.jeecg.modules.member.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.member.api.MemberGrantFacade;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MemberGrantFacadeImpl implements MemberGrantFacade {

    private final IFdUserService userService;
    private final MemberEntitlementService entitlementService;

    @Override
    public void grantDays(Long userId, int days, String source, String orderId, String remark) {
        FdUser user = userService.getUserById(userId);
        if (user == null) {
            log.warn("开通会员天数失败，用户不存在 userId={}", userId);
            return;
        }
        entitlementService.grantDays(user, days, source, orderId, remark);
    }
}
