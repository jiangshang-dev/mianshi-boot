package org.jeecg.modules.mall.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.mall.api.PointsFacade;
import org.jeecg.modules.mall.api.PointsLedgerItem;
import org.jeecg.modules.mall.entity.CoPointsLedger;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class PointsFacadeImpl implements PointsFacade {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");

    private final IFdUserService userService;
    private final CoPointsLedgerService ledgerService;

    @Override
    public int balance(Long userId) {
        FdUser user = userService.getUserById(userId);
        if (user == null || user.getPoints() == null) {
            return 0;
        }
        return user.getPoints();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int add(Long userId, int amount, String bizType, String bizId, String remark) {
        if (userId == null || amount <= 0) {
            return balance(userId);
        }
        FdUser user = mustUser(userId);
        int after = nvl(user.getPoints()) + amount;
        user.setPoints(after);
        user.setUpdateTime(System.currentTimeMillis());
        userService.updateById(user);
        saveLedger(userId, amount, after, bizType, bizId, remark);
        log.info("积分增加 userId={} amount={} biz={} after={}", userId, amount, bizType, after);
        return after;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean addOnce(Long userId, int amount, String bizType, String bizId, String remark) {
        if (userId == null || amount <= 0 || StringUtils.isAnyBlank(bizType, bizId)) {
            return false;
        }
        Long exists = ledgerService.lambdaQuery()
                .eq(CoPointsLedger::getUserId, userId)
                .eq(CoPointsLedger::getBizType, bizType)
                .eq(CoPointsLedger::getBizId, bizId)
                .count();
        if (exists != null && exists > 0) {
            return false;
        }
        add(userId, amount, bizType, bizId, remark);
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int deduct(Long userId, int amount, String bizType, String bizId, String remark) {
        if (userId == null || amount <= 0) {
            throw new JeecgBootException("积分价格未配置");
        }
        FdUser user = mustUser(userId);
        int balance = nvl(user.getPoints());
        if (balance < amount) {
            throw new JeecgBootException("积分不足");
        }
        int after = balance - amount;
        user.setPoints(after);
        user.setUpdateTime(System.currentTimeMillis());
        userService.updateById(user);
        saveLedger(userId, -amount, after, bizType, bizId, remark);
        log.info("积分扣减 userId={} amount={} biz={} after={}", userId, amount, bizType, after);
        return after;
    }

    @Override
    public int sumToday(Long userId, String bizType) {
        if (userId == null || StringUtils.isBlank(bizType)) {
            return 0;
        }
        Date start = Date.from(LocalDate.now(ZONE).atStartOfDay(ZONE).toInstant());
        List<CoPointsLedger> rows = ledgerService.lambdaQuery()
                .eq(CoPointsLedger::getUserId, userId)
                .eq(CoPointsLedger::getBizType, bizType)
                .ge(CoPointsLedger::getCreateTime, start)
                .list();
        int sum = 0;
        for (CoPointsLedger row : rows) {
            if (row.getChangeAmount() != null && row.getChangeAmount() > 0) {
                sum += row.getChangeAmount();
            }
        }
        return sum;
    }

    @Override
    public List<PointsLedgerItem> recent(Long userId, int limit) {
        List<PointsLedgerItem> list = new ArrayList<>();
        if (userId == null) {
            return list;
        }
        int size = limit <= 0 ? 20 : Math.min(limit, 50);
        List<CoPointsLedger> rows = ledgerService.lambdaQuery()
                .eq(CoPointsLedger::getUserId, userId)
                .orderByDesc(CoPointsLedger::getCreateTime)
                .last("limit " + size)
                .list();
        SimpleDateFormat fmt = new SimpleDateFormat("yyyy-MM-dd HH:mm");
        for (CoPointsLedger row : rows) {
            PointsLedgerItem item = new PointsLedgerItem();
            item.setId(row.getId());
            item.setChangeAmount(row.getChangeAmount());
            item.setBalanceAfter(row.getBalanceAfter());
            item.setBizType(row.getBizType());
            item.setRemark(row.getRemark());
            item.setCreateTime(row.getCreateTime() == null ? "" : fmt.format(row.getCreateTime()));
            list.add(item);
        }
        return list;
    }

    private void saveLedger(Long userId, int change, int after, String bizType, String bizId, String remark) {
        CoPointsLedger row = new CoPointsLedger();
        row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        row.setCreateTime(new Date());
        row.setUserId(userId);
        row.setChangeAmount(change);
        row.setBalanceAfter(after);
        row.setBizType(bizType);
        row.setBizId(bizId);
        row.setRemark(remark);
        ledgerService.save(row);
    }

    private FdUser mustUser(Long userId) {
        FdUser user = userService.getUserById(userId);
        if (user == null) {
            throw new JeecgBootException("用户不存在");
        }
        return user;
    }

    private static int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
