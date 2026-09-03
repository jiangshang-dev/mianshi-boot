package org.jeecg.modules.mall.util;

import org.jeecg.modules.mall.entity.CoMallProduct;
import org.jeecg.modules.user.entity.FdUser;

public final class MallVipPrice {
    public static final String CASH_NONE = "none";
    public static final String CASH_FREE = "free";
    public static final String CASH_DISCOUNT = "discount";

    private MallVipPrice() {
    }

    public static boolean isVip(FdUser user) {
        if (user == null || user.getMemberStatus() == null || user.getMemberStatus() != 1) {
            return false;
        }
        Long expire = user.getMemberExpireTime();
        if (expire == null || expire <= 0) {
            return true;
        }
        return expire > System.currentTimeMillis();
    }

    public static boolean pointsFree(CoMallProduct product, boolean vip) {
        if (!vip || product == null) {
            return false;
        }
        return product.getVipPointsFree() == null || product.getVipPointsFree() == 1;
    }

    public static boolean cashFree(CoMallProduct product, boolean vip) {
        return vip && product != null && CASH_FREE.equals(product.getVipCashType());
    }

    public static int pointsCost(CoMallProduct product, boolean vip, int qty) {
        if (pointsFree(product, vip)) {
            return 0;
        }
        int unit = product == null || product.getPointsPrice() == null ? 0 : product.getPointsPrice();
        return Math.max(unit, 0) * qty;
    }

    public static int cashGoodsFen(CoMallProduct product, boolean vip, int qty) {
        int unit = product == null || product.getPriceFen() == null ? 0 : product.getPriceFen();
        int goods = Math.max(unit, 0) * qty;
        if (!vip || product == null) {
            return goods;
        }
        if (CASH_FREE.equals(product.getVipCashType())) {
            return 0;
        }
        if (CASH_DISCOUNT.equals(product.getVipCashType())) {
            int pct = product.getVipDiscountPct() == null ? 80 : product.getVipDiscountPct();
            if (pct < 1) {
                pct = 1;
            }
            if (pct > 99) {
                pct = 99;
            }
            return goods * pct / 100;
        }
        return goods;
    }

    public static void fillDisplay(CoMallProduct product, FdUser user) {
        if (product == null) {
            return;
        }
        boolean vip = isVip(user);
        product.setVipActive(vip);
        product.setEffectivePointsPrice(pointsCost(product, vip, 1));
        product.setEffectivePriceFen(cashGoodsFen(product, vip, 1));
    }
}
