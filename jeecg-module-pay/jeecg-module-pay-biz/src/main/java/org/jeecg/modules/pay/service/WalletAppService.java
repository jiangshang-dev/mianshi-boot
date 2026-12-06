package org.jeecg.modules.pay.service;

import lombok.RequiredArgsConstructor;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 创作者钱包与收益（首期仅展示与提现申请，打款由运营线下完成）。
 */
@Service
@RequiredArgsConstructor
public class WalletAppService {

    private final JdbcTemplate jdbcTemplate;

    public Map<String, Object> me(Long userId) {
        Map<String, Object> out = new HashMap<>();
        List<Map<String, Object>> wallets = jdbcTemplate.queryForList(
                "select available_fen, pending_fen, frozen_fen, total_income_fen, total_withdraw_fen from co_user_wallet where user_id = ?",
                userId);
        Map<String, Object> wallet = wallets.isEmpty() ? new HashMap<>() : wallets.get(0);
        out.put("availableFen", intValue(wallet.get("available_fen")));
        out.put("pendingFen", intValue(wallet.get("pending_fen")));
        out.put("frozenFen", intValue(wallet.get("frozen_fen")));
        out.put("totalIncomeFen", intValue(wallet.get("total_income_fen")));
        out.put("totalWithdrawFen", intValue(wallet.get("total_withdraw_fen")));
        out.put("ledger", jdbcTemplate.queryForList(
                "select change_type, amount_fen, balance_fen, remark, create_time from co_wallet_ledger where user_id = ? order by create_time desc limit 20",
                userId));
        out.put("withdraws", jdbcTemplate.queryForList(
                "select id, amount_fen, actual_fen, account_type, account_name, status, create_time from co_withdraw_apply where user_id = ? order by create_time desc limit 10",
                userId));
        return out;
    }

    @Transactional(rollbackFor = Exception.class)
    public Map<String, Object> withdraw(Long userId, Integer amountFen, String accountName, String accountNo) {
        if (amountFen == null || amountFen < 100) {
            throw new JeecgBootException("提现金额不能低于 1 元");
        }
        if (accountName == null || accountName.trim().isEmpty() || accountNo == null || accountNo.trim().isEmpty()) {
            throw new JeecgBootException("请填写收款支付宝姓名与账号");
        }
        List<Map<String, Object>> wallets = jdbcTemplate.queryForList(
                "select id, available_fen from co_user_wallet where user_id = ? for update", userId);
        if (wallets.isEmpty()) {
            throw new JeecgBootException("暂无可提现余额");
        }
        int available = intValue(wallets.get(0).get("available_fen"));
        if (available < amountFen) {
            throw new JeecgBootException("可提现余额不足");
        }
        Date now = new Date();
        String withdrawId = IdGeneratorUtil.getSnowflakeNextIdStr();
        jdbcTemplate.update(
                "insert into co_withdraw_apply (id, user_id, amount_fen, fee_fen, actual_fen, account_type, account_name, account_no, status, create_time, update_time) values (?,?,?,?,?,?,?,?,0,?,?)",
                withdrawId, userId, amountFen, 0, amountFen, "ALIPAY", accountName.trim(), accountNo.trim(), now, now);
        int balance = available - amountFen;
        jdbcTemplate.update(
                "update co_user_wallet set available_fen = ?, frozen_fen = frozen_fen + ?, update_time = ? where user_id = ?",
                balance, amountFen, now, userId);
        jdbcTemplate.update(
                "insert into co_wallet_ledger (id, user_id, change_type, amount_fen, balance_fen, biz_type, biz_id, remark, create_time) values (?,?,?,?,?,?,?,?,?)",
                IdGeneratorUtil.getSnowflakeNextIdStr(), userId, "WITHDRAW_APPLY", -amountFen, balance,
                "WITHDRAW", withdrawId, "提现申请待运营打款", now);
        Map<String, Object> out = new HashMap<>();
        out.put("id", withdrawId);
        out.put("amountFen", amountFen);
        return out;
    }

    public Map<String, Object> earnings(Long userId, Integer pageNo, Integer pageSize) {
        int no = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 100);
        Map<String, Object> out = new HashMap<>();
        Integer total = jdbcTemplate.queryForObject(
                "select count(*) from co_earning_ledger where user_id = ?", Integer.class, userId);
        List<Map<String, Object>> records = jdbcTemplate.queryForList(
                "select source_type, biz_type, order_id, gross_fen, platform_fee_fen, net_fen, status, remark, create_time from co_earning_ledger where user_id = ? order by create_time desc limit ? offset ?",
                userId, size, (no - 1) * size);
        out.put("records", records);
        out.put("total", total == null ? 0 : total);
        Integer pending = jdbcTemplate.queryForObject(
                "select coalesce(sum(net_fen),0) from co_earning_ledger where user_id = ? and status = 'PENDING'",
                Integer.class, userId);
        Integer settled = jdbcTemplate.queryForObject(
                "select coalesce(sum(net_fen),0) from co_earning_ledger where user_id = ? and status = 'SETTLED'",
                Integer.class, userId);
        out.put("pendingFen", pending == null ? 0 : pending);
        out.put("settledFen", settled == null ? 0 : settled);
        return out;
    }

    private int intValue(Object value) {
        return value instanceof Number ? ((Number) value).intValue() : 0;
    }
}
