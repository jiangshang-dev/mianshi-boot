package org.jeecg.modules.mall.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.mall.api.PointsFacade;
import org.jeecg.modules.mall.dto.MallIapVerifyDTO;
import org.jeecg.modules.mall.dto.MallOrderCreateDTO;
import org.jeecg.modules.mall.dto.MallShipDTO;
import org.jeecg.modules.mall.dto.PointsAdjustDTO;
import org.jeecg.modules.mall.entity.CoMallAddress;
import org.jeecg.modules.mall.entity.CoMallOrder;
import org.jeecg.modules.mall.entity.CoMallProduct;
import org.jeecg.modules.mall.util.MallVipPrice;
import org.jeecg.modules.member.api.MemberGrantFacade;
import org.jeecg.modules.pay.api.IapPayFacade;
import org.jeecg.modules.pay.api.IapPurchaseSnapshot;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class MallTradeService {

    public static final String VIRTUAL = "virtual";
    public static final String PHYSICAL = "physical";
    public static final String PAN = "pan";
    public static final String POINTS = "points";
    public static final String CASH = "cash";
    public static final String BOTH = "both";
    public static final String PENDING_PAY = "pending_pay";
    public static final String PAID = "paid";
    public static final String SHIPPED = "shipped";
    public static final String RECEIVED = "received";
    public static final String CANCELLED = "cancelled";

    private final CoMallProductService productService;
    private final CoMallAddressService addressService;
    private final CoMallOrderService orderService;
    private final PointsFacade pointsFacade;
    private final IFdUserService userService;
    private final ObjectProvider<MemberGrantFacade> memberGrant;
    private final ObjectProvider<IapPayFacade> iapPay;

    public List<CoMallProduct> listOnSale() {
        return listOnSale(null);
    }

    public List<CoMallProduct> listOnSale(String categoryId) {
        var query = productService.lambdaQuery()
                .eq(CoMallProduct::getStatus, 1);
        if (StringUtils.isNotBlank(categoryId)) {
            query.eq(CoMallProduct::getCategoryId, categoryId);
        }
        return query.orderByAsc(CoMallProduct::getSortNo).list();
    }

    public List<CoMallAddress> listAddress(Long userId) {
        return addressService.lambdaQuery()
                .eq(CoMallAddress::getUserId, userId)
                .orderByDesc(CoMallAddress::getIsDefault)
                .orderByDesc(CoMallAddress::getUpdateTime)
                .list();
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallAddress saveAddress(FdUser user, CoMallAddress req) {
        if (user == null || user.getId() == null) {
            throw new JeecgBootException("请先登录");
        }
        return persistAddress(user.getId(), req, true);
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallAddress saveAddressAdmin(CoMallAddress req) {
        if (req == null || req.getUserId() == null) {
            throw new JeecgBootException("请选择用户");
        }
        FdUser user = userService.getById(req.getUserId());
        if (user == null) {
            throw new JeecgBootException("用户不存在");
        }
        return persistAddress(req.getUserId(), req, false);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteAddress(FdUser user, String id) {
        CoMallAddress row = addressService.getById(id);
        if (row == null || !user.getId().equals(row.getUserId())) {
            throw new JeecgBootException("地址不存在");
        }
        addressService.removeById(id);
        log.info("删除收货地址 userId={} addrId={}", user.getId(), id);
    }

    @Transactional(rollbackFor = Exception.class)
    public void deleteAddressAdmin(String id) {
        if (StringUtils.isBlank(id)) {
            throw new JeecgBootException("地址不存在");
        }
        CoMallAddress row = addressService.getById(id);
        if (row == null) {
            throw new JeecgBootException("地址不存在");
        }
        addressService.removeById(id);
        log.info("后台删除收货地址 addrId={} userId={}", id, row.getUserId());
    }

    private CoMallAddress persistAddress(Long userId, CoMallAddress req, boolean mustOwn) {
        if (req == null || StringUtils.isAnyBlank(req.getReceiverName(), req.getReceiverPhone(), req.getDetail(),
                req.getProvince(), req.getCity())) {
            throw new JeecgBootException("请填写收货人、手机号、省市区和详细地址");
        }
        Date now = new Date();
        boolean isAdd = StringUtils.isBlank(req.getId());
        CoMallAddress row = isAdd ? new CoMallAddress() : addressService.getById(req.getId());
        if (!isAdd && row == null) {
            throw new JeecgBootException("地址不存在");
        }
        if (!isAdd && mustOwn && !userId.equals(row.getUserId())) {
            throw new JeecgBootException("地址不存在");
        }
        if (isAdd) {
            row.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
            row.setCreateTime(now);
        }
        row.setUserId(userId);
        row.setUpdateTime(now);
        row.setReceiverName(req.getReceiverName().trim());
        row.setReceiverPhone(req.getReceiverPhone().trim());
        row.setProvince(req.getProvince().trim());
        row.setCity(req.getCity().trim());
        row.setDistrict(StringUtils.trimToEmpty(req.getDistrict()));
        row.setDetail(req.getDetail().trim());
        int def = req.getIsDefault() != null && req.getIsDefault() == 1 ? 1 : 0;
        row.setIsDefault(def);
        if (def == 1) {
            clearDefault(userId, row.getId());
        }
        if (isAdd) {
            addressService.save(row);
        } else {
            addressService.updateById(row);
        }
        log.info("保存收货地址 userId={} addrId={} admin={}", userId, row.getId(), !mustOwn);
        return row;
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallOrder createOrder(FdUser user, MallOrderCreateDTO dto) {
        if (dto == null || StringUtils.isBlank(dto.getProductId())) {
            throw new JeecgBootException("请选择商品");
        }
        int qty = dto.getQuantity() == null || dto.getQuantity() < 1 ? 1 : dto.getQuantity();
        CoMallProduct product = productService.getById(dto.getProductId());
        if (product == null || product.getStatus() == null || product.getStatus() != 1) {
            throw new JeecgBootException("商品已下架");
        }
        int stock = nvl(product.getStock(), -1);
        if (stock >= 0 && stock < qty) {
            throw new JeecgBootException("库存不足");
        }
        boolean physical = PHYSICAL.equals(product.getGoodsType());
        String payType = resolvePayType(product, dto);
        boolean pointsPay = POINTS.equals(payType);
        if (!pointsPay) {
            CoMallOrder pending = findPendingCash(user.getId(), product.getId());
            if (pending != null) {
                closeExtraPendings(user.getId(), product.getId(), pending.getId());
                fillIapMeta(pending, product);
                log.info("复用待支付订单 orderNo={} userId={} product={}",
                        pending.getOrderNo(), user.getId(), product.getId());
                return pending;
            }
        }
        CoMallAddress address = null;
        if (physical) {
            address = resolveAddress(user.getId(), dto.getAddressId());
        }
        Date now = new Date();
        CoMallOrder order = new CoMallOrder();
        order.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        order.setCreateTime(now);
        order.setUpdateTime(now);
        order.setOrderNo("M" + IdGeneratorUtil.getSnowflakeNextIdStr());
        order.setUserId(user.getId());
        order.setProductId(product.getId());
        order.setProductName(product.getName());
        order.setCoverUrl(product.getCoverUrl());
        order.setGoodsType(resolveGoodsType(product));
        order.setPayType(payType);
        order.setQuantity(qty);
        order.setBuyerRemark(StringUtils.trimToEmpty(dto.getRemark()));
        if (physical) {
            order.setReceiverName(address.getReceiverName());
            order.setReceiverPhone(address.getReceiverPhone());
            order.setReceiverRegion(joinRegion(address));
            order.setReceiverDetail(address.getDetail());
        }
        int freight = physical ? nvl(product.getFreightFen(), 0) : 0;
        order.setFreightFen(freight);
        boolean vip = MallVipPrice.isVip(user);
        if (pointsPay) {
            if (!MallVipPrice.pointsFree(product, vip) && nvl(product.getPointsPrice(), 0) <= 0) {
                throw new JeecgBootException("该商品未设置积分价");
            }
            int cost = MallVipPrice.pointsCost(product, vip, qty);
            order.setPointsCost(cost);
            order.setAmountFen(0);
            order.setPayAmountFen(0);
            if (cost > 0) {
                pointsFacade.deduct(user.getId(), cost, "mall_pay", order.getId(), "兑换 " + product.getName());
            }
            occupyStock(product, qty);
            markPaid(order, product, physical, now, POINTS);
        } else {
            if (!MallVipPrice.cashFree(product, vip) && nvl(product.getPriceFen(), 0) <= 0) {
                throw new JeecgBootException("该商品未设置现金价");
            }
            int goods = MallVipPrice.cashGoodsFen(product, vip, qty);
            order.setPointsCost(0);
            order.setAmountFen(goods);
            order.setPayAmountFen(goods + freight);
            occupyStock(product, qty);
            if (goods + freight <= 0) {
                markPaid(order, product, physical, now, "manual");
            } else {
                order.setPayChannel("huawei_iap");
                order.setIapProductId(product.getIapProductId());
                order.setStatus(PENDING_PAY);
            }
        }
        orderService.save(order);
        if (RECEIVED.equals(order.getStatus())) {
            fulfillMember(order, product);
        }
        fillIapMeta(order, product);
        log.info("下单成功 orderNo={} userId={} vip={} pay={} points={} cash={} status={}",
                order.getOrderNo(), user.getId(), vip, order.getPayType(),
                order.getPointsCost(), order.getPayAmountFen(), order.getStatus());
        return order;
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallOrder payByIap(FdUser user, String orderId, MallIapVerifyDTO dto) {
        CoMallOrder order = mustOwn(user.getId(), orderId);
        return settleIap(user, order, dto);
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallOrder payByIapRestore(FdUser user, MallIapVerifyDTO dto) {
        IapPayFacade facade = requireIap();
        IapPurchaseSnapshot snap = facade.verifyPurchase(
                dto == null ? null : dto.getJwsPurchaseOrder(),
                dto == null ? null : dto.getPurchaseData(),
                dto == null ? null : dto.getProductId());
        CoMallOrder byToken = findByPurchaseToken(snap.getPurchaseToken());
        if (byToken != null) {
            if (!user.getId().equals(byToken.getUserId())) {
                throw new JeecgBootException("该购买已绑定其他账号");
            }
            fillIapMeta(byToken, productService.getById(byToken.getProductId()));
            return byToken;
        }
        CoMallProduct product = findProductByIapId(snap.getProductId());
        if (product == null) {
            throw new JeecgBootException("非商城商品");
        }
        CoMallOrder pending = findPendingCash(user.getId(), product.getId());
        if (pending == null) {
            throw new JeecgBootException("没有待支付订单");
        }
        return settleIap(user, pending, dto);
    }

    public void fillIapMeta(CoMallOrder order, CoMallProduct product) {
        if (order == null) {
            return;
        }
        CoMallProduct src = product != null ? product : productService.getById(order.getProductId());
        if (src == null) {
            return;
        }
        if (StringUtils.isBlank(order.getIapProductId())) {
            order.setIapProductId(src.getIapProductId());
        }
        order.setIapType(iapTypeOf(src));
        src.setIapType(iapTypeOf(src));
    }

    public static String iapTypeOf(CoMallProduct product) {
        if (product != null && VIRTUAL.equals(product.getGoodsType()) && nvl(product.getMemberDays(), 0) > 0) {
            return "nonrenew_sub";
        }
        return "consumable";
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallOrder cancel(FdUser user, String orderId) {
        CoMallOrder order = mustOwn(user.getId(), orderId);
        if (SHIPPED.equals(order.getStatus()) || RECEIVED.equals(order.getStatus())) {
            throw new JeecgBootException("已发货订单不能取消");
        }
        if (CANCELLED.equals(order.getStatus())) {
            return order;
        }
        restoreStock(order);
        if (PAID.equals(order.getStatus()) && POINTS.equals(order.getPayType()) && nvl(order.getPointsCost(), 0) > 0) {
            FdUser latest = userService.getUserById(user.getId());
            pointsFacade.add(latest.getId(), order.getPointsCost(), "mall_refund", order.getId(), "取消订单退回积分");
        }
        Date now = new Date();
        order.setStatus(CANCELLED);
        order.setCancelTime(now);
        order.setUpdateTime(now);
        orderService.updateById(order);
        log.info("取消订单 orderNo={} userId={}", order.getOrderNo(), user.getId());
        return order;
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallOrder confirmReceive(FdUser user, String orderId) {
        CoMallOrder order = mustOwn(user.getId(), orderId);
        if (!SHIPPED.equals(order.getStatus())) {
            throw new JeecgBootException("只有已发货订单可以确认收货");
        }
        Date now = new Date();
        order.setStatus(RECEIVED);
        order.setReceiveTime(now);
        order.setUpdateTime(now);
        orderService.updateById(order);
        log.info("确认收货 orderNo={} userId={}", order.getOrderNo(), user.getId());
        return order;
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallOrder markPaid(String orderId, String remark) {
        CoMallOrder order = mustOrder(orderId);
        if (!PENDING_PAY.equals(order.getStatus())) {
            throw new JeecgBootException("当前状态不能确认收款");
        }
        Date now = new Date();
        order.setStatus(PAID);
        order.setPaidTime(now);
        order.setUpdateTime(now);
        if (StringUtils.isNotBlank(remark)) {
            order.setAdminRemark(remark);
        }
        if (!PHYSICAL.equals(order.getGoodsType())) {
            order.setStatus(RECEIVED);
            order.setReceiveTime(now);
            CoMallProduct product = productService.getById(order.getProductId());
            attachPan(order, product);
            fulfillMember(order, product);
        }
        orderService.updateById(order);
        log.info("确认收款 orderNo={} goods={}", order.getOrderNo(), order.getGoodsType());
        return order;
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallOrder ship(String orderId, MallShipDTO dto) {
        CoMallOrder order = mustOrder(orderId);
        if (!PAID.equals(order.getStatus())) {
            throw new JeecgBootException("已支付的实物订单才能发货");
        }
        if (!PHYSICAL.equals(order.getGoodsType())) {
            throw new JeecgBootException("虚拟商品无需发货");
        }
        Date now = new Date();
        order.setStatus(SHIPPED);
        order.setShipTime(now);
        order.setUpdateTime(now);
        if (dto != null) {
            order.setLogisticsCompany(StringUtils.trimToEmpty(dto.getLogisticsCompany()));
            order.setLogisticsNo(StringUtils.trimToEmpty(dto.getLogisticsNo()));
            if (StringUtils.isNotBlank(dto.getAdminRemark())) {
                order.setAdminRemark(dto.getAdminRemark());
            }
        }
        orderService.updateById(order);
        log.info("发货 orderNo={} logistics={}", order.getOrderNo(), order.getLogisticsNo());
        return order;
    }

    @Transactional(rollbackFor = Exception.class)
    public CoMallOrder adminCancel(String orderId, String remark) {
        CoMallOrder order = mustOrder(orderId);
        if (RECEIVED.equals(order.getStatus()) || CANCELLED.equals(order.getStatus())) {
            throw new JeecgBootException("当前状态不能关闭");
        }
        restoreStock(order);
        if ((PAID.equals(order.getStatus()) || SHIPPED.equals(order.getStatus()))
                && POINTS.equals(order.getPayType()) && nvl(order.getPointsCost(), 0) > 0) {
            FdUser user = userService.getUserById(order.getUserId());
            pointsFacade.add(user.getId(), order.getPointsCost(), "mall_refund", order.getId(), "后台关闭订单退回积分");
        }
        Date now = new Date();
        order.setStatus(CANCELLED);
        order.setCancelTime(now);
        order.setUpdateTime(now);
        if (StringUtils.isNotBlank(remark)) {
            order.setAdminRemark(remark);
        }
        orderService.updateById(order);
        log.info("后台关闭订单 orderNo={}", order.getOrderNo());
        return order;
    }

    @Transactional(rollbackFor = Exception.class)
    public void adjustPoints(PointsAdjustDTO dto) {
        if (dto == null || dto.getUserId() == null || dto.getAmount() == null || dto.getAmount() == 0) {
            throw new JeecgBootException("用户和调账积分不能为空");
        }
        FdUser user = userService.getUserById(dto.getUserId());
        if (user == null) {
            throw new JeecgBootException("用户不存在");
        }
        if (dto.getAmount() > 0) {
            pointsFacade.add(user.getId(), dto.getAmount(), "admin_adjust",
                    IdGeneratorUtil.getSnowflakeNextIdStr(), StringUtils.defaultIfBlank(dto.getRemark(), "后台调账"));
        } else {
            pointsFacade.deduct(user.getId(), -dto.getAmount(), "admin_adjust",
                    IdGeneratorUtil.getSnowflakeNextIdStr(), StringUtils.defaultIfBlank(dto.getRemark(), "后台调账"));
        }
        log.info("积分调账 userId={} amount={}", dto.getUserId(), dto.getAmount());
    }

    public List<CoMallOrder> listMine(Long userId) {
        return orderService.lambdaQuery()
                .eq(CoMallOrder::getUserId, userId)
                .orderByDesc(CoMallOrder::getCreateTime)
                .list();
    }

    private String resolvePayType(CoMallProduct product, MallOrderCreateDTO dto) {
        String productPay = StringUtils.defaultIfBlank(product.getPayType(), POINTS);
        if (BOTH.equals(productPay)) {
            String chosen = dto == null ? "" : StringUtils.trimToEmpty(dto.getPayType());
            if (!POINTS.equals(chosen) && !CASH.equals(chosen)) {
                throw new JeecgBootException("请选择积分或现金支付");
            }
            return chosen;
        }
        return CASH.equals(productPay) ? CASH : POINTS;
    }

    private String resolveGoodsType(CoMallProduct product) {
        if (PHYSICAL.equals(product.getGoodsType())) {
            return PHYSICAL;
        }
        if (PAN.equals(product.getGoodsType())) {
            if (StringUtils.isBlank(product.getPanUrl())) {
                throw new JeecgBootException("网盘商品未配置链接");
            }
            return PAN;
        }
        return VIRTUAL;
    }

    private CoMallOrder settleIap(FdUser user, CoMallOrder order, MallIapVerifyDTO dto) {
        if (RECEIVED.equals(order.getStatus()) || PAID.equals(order.getStatus()) || SHIPPED.equals(order.getStatus())) {
            fillIapMeta(order, productService.getById(order.getProductId()));
            return order;
        }
        if (!PENDING_PAY.equals(order.getStatus())) {
            throw new JeecgBootException("当前订单不能支付");
        }
        IapPayFacade facade = requireIap();
        IapPurchaseSnapshot snap = facade.verifyPurchase(
                dto == null ? null : dto.getJwsPurchaseOrder(),
                dto == null ? null : dto.getPurchaseData(),
                dto == null ? null : dto.getProductId());
        CoMallProduct product = productService.getById(order.getProductId());
        if (product == null) {
            throw new JeecgBootException("商品不存在");
        }
        if (StringUtils.isBlank(product.getIapProductId())) {
            throw new JeecgBootException("该商品未配置华为支付");
        }
        if (!product.getIapProductId().equals(snap.getProductId())) {
            throw new JeecgBootException("支付商品与订单不一致");
        }
        CoMallOrder byToken = findByPurchaseToken(snap.getPurchaseToken());
        if (byToken != null) {
            if (!user.getId().equals(byToken.getUserId())) {
                throw new JeecgBootException("该购买已绑定其他账号");
            }
            fillIapMeta(byToken, productService.getById(byToken.getProductId()));
            return byToken;
        }
        Date now = new Date();
        order.setIapProductId(product.getIapProductId());
        order.setIapOrderId(snap.getPurchaseOrderId());
        order.setIapPurchaseToken(snap.getPurchaseToken());
        markPaid(order, product, PHYSICAL.equals(order.getGoodsType()), now, "huawei_iap");
        if (!PHYSICAL.equals(order.getGoodsType())) {
            fulfillMember(order, product);
        }
        orderService.updateById(order);
        facade.confirmShipped(snap.getPurchaseOrderId(), snap.getPurchaseToken());
        fillIapMeta(order, product);
        log.info("商城 IAP 验单成功 orderNo={} iapOrder={} userId={}",
                order.getOrderNo(), snap.getPurchaseOrderId(), user.getId());
        return order;
    }

    private IapPayFacade requireIap() {
        IapPayFacade facade = iapPay.getIfAvailable();
        if (facade == null) {
            throw new JeecgBootException("华为支付未启用");
        }
        return facade;
    }

    private void closeExtraPendings(Long userId, String productId, String keepId) {
        List<CoMallOrder> extras = orderService.lambdaQuery()
                .eq(CoMallOrder::getUserId, userId)
                .eq(CoMallOrder::getProductId, productId)
                .eq(CoMallOrder::getPayType, CASH)
                .eq(CoMallOrder::getStatus, PENDING_PAY)
                .ne(CoMallOrder::getId, keepId)
                .list();
        Date now = new Date();
        for (CoMallOrder extra : extras) {
            restoreStock(extra);
            extra.setStatus(CANCELLED);
            extra.setCancelTime(now);
            extra.setUpdateTime(now);
            extra.setAdminRemark("合并重复待支付订单");
            orderService.updateById(extra);
            log.info("关闭重复待支付订单 orderNo={}", extra.getOrderNo());
        }
    }

    private CoMallOrder findPendingCash(Long userId, String productId) {
        return orderService.lambdaQuery()
                .eq(CoMallOrder::getUserId, userId)
                .eq(CoMallOrder::getProductId, productId)
                .eq(CoMallOrder::getPayType, CASH)
                .eq(CoMallOrder::getStatus, PENDING_PAY)
                .orderByAsc(CoMallOrder::getCreateTime)
                .last("LIMIT 1")
                .one();
    }

    private CoMallOrder findByPurchaseToken(String token) {
        if (StringUtils.isBlank(token)) {
            return null;
        }
        return orderService.lambdaQuery()
                .eq(CoMallOrder::getIapPurchaseToken, token)
                .last("LIMIT 1")
                .one();
    }

    private CoMallProduct findProductByIapId(String iapProductId) {
        if (StringUtils.isBlank(iapProductId)) {
            return null;
        }
        return productService.lambdaQuery()
                .eq(CoMallProduct::getIapProductId, iapProductId)
                .eq(CoMallProduct::getStatus, 1)
                .last("LIMIT 1")
                .one();
    }

    private void markPaid(CoMallOrder order, CoMallProduct product, boolean physical, Date now, String channel) {
        order.setPayChannel(channel);
        order.setPaidTime(now);
        if (physical) {
            order.setStatus(PAID);
        } else {
            order.setStatus(RECEIVED);
            order.setReceiveTime(now);
            attachPan(order, product);
        }
    }

    private void attachPan(CoMallOrder order, CoMallProduct product) {
        if (order == null || product == null) {
            return;
        }
        if (PAN.equals(product.getGoodsType()) || StringUtils.isNotBlank(product.getPanUrl())) {
            order.setPanUrl(StringUtils.trimToEmpty(product.getPanUrl()));
            order.setPanCode(StringUtils.trimToEmpty(product.getPanCode()));
        }
    }

    private void fulfillMember(CoMallOrder order, CoMallProduct product) {
        if (order == null || product == null || !VIRTUAL.equals(order.getGoodsType())) {
            return;
        }
        int days = nvl(product.getMemberDays(), 0) * nvl(order.getQuantity(), 1);
        if (days <= 0) {
            return;
        }
        MemberGrantFacade facade = memberGrant.getIfAvailable();
        if (facade == null) {
            log.warn("MemberGrantFacade 不可用，跳过开通会员 orderNo={}", order.getOrderNo());
            return;
        }
        facade.grantDays(order.getUserId(), days, "mall", order.getId(),
                "商城兑换" + days + "天会员 · " + product.getName());
        log.info("商城兑换会员 orderNo={} userId={} days={}", order.getOrderNo(), order.getUserId(), days);
    }

    private CoMallAddress resolveAddress(Long userId, String addressId) {
        CoMallAddress address;
        if (StringUtils.isNotBlank(addressId)) {
            address = addressService.getById(addressId);
        } else {
            address = addressService.lambdaQuery()
                    .eq(CoMallAddress::getUserId, userId)
                    .eq(CoMallAddress::getIsDefault, 1)
                    .one();
            if (address == null) {
                List<CoMallAddress> list = listAddress(userId);
                address = list.isEmpty() ? null : list.get(0);
            }
        }
        if (address == null || !userId.equals(address.getUserId())) {
            throw new JeecgBootException("实物商品请先填写收货地址");
        }
        return address;
    }

    private void clearDefault(Long userId, String keepId) {
        List<CoMallAddress> list = addressService.lambdaQuery()
                .eq(CoMallAddress::getUserId, userId)
                .eq(CoMallAddress::getIsDefault, 1)
                .list();
        for (CoMallAddress item : list) {
            if (!item.getId().equals(keepId)) {
                item.setIsDefault(0);
                addressService.updateById(item);
            }
        }
    }

    private void occupyStock(CoMallProduct product, int qty) {
        int stock = nvl(product.getStock(), -1);
        if (stock >= 0) {
            product.setStock(stock - qty);
        }
        product.setSoldCount(nvl(product.getSoldCount(), 0) + qty);
        product.setUpdateTime(new Date());
        productService.updateById(product);
    }

    private void restoreStock(CoMallOrder order) {
        CoMallProduct product = productService.getById(order.getProductId());
        if (product == null) {
            return;
        }
        int qty = nvl(order.getQuantity(), 1);
        int stock = nvl(product.getStock(), -1);
        if (stock >= 0) {
            product.setStock(stock + qty);
        }
        int sold = nvl(product.getSoldCount(), 0) - qty;
        product.setSoldCount(Math.max(0, sold));
        product.setUpdateTime(new Date());
        productService.updateById(product);
    }

    private CoMallOrder mustOwn(Long userId, String orderId) {
        CoMallOrder order = mustOrder(orderId);
        if (!userId.equals(order.getUserId())) {
            throw new JeecgBootException("订单不存在");
        }
        return order;
    }

    private CoMallOrder mustOrder(String orderId) {
        CoMallOrder order = orderService.getById(orderId);
        if (order == null) {
            throw new JeecgBootException("订单不存在");
        }
        return order;
    }

    private static String joinRegion(CoMallAddress address) {
        return StringUtils.trimToEmpty(address.getProvince())
                + StringUtils.trimToEmpty(address.getCity())
                + StringUtils.trimToEmpty(address.getDistrict());
    }

    private static int nvl(Integer value, int fallback) {
        return value == null ? fallback : value;
    }
}
