package org.jeecg.modules.mall.controller.app;

import com.baomidou.mybatisplus.core.metadata.IPage;
import org.jeecg.common.aspect.annotation.AutoLog;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mall.dto.MallIapVerifyDTO;
import org.jeecg.modules.mall.dto.MallMeVO;
import org.jeecg.modules.mall.dto.MallOrderCreateDTO;
import org.jeecg.modules.mall.entity.CoMallAddress;
import org.jeecg.modules.mall.entity.CoMallOrder;
import org.jeecg.modules.mall.entity.CoMallCategory;
import org.jeecg.modules.mall.entity.CoMallProduct;
import org.jeecg.modules.mall.service.CoMallCategoryService;
import org.jeecg.modules.mall.service.CoMallOrderService;
import org.jeecg.modules.mall.service.CoMallProductService;
import org.jeecg.modules.mall.service.MallTradeService;
import org.jeecg.modules.mall.util.MallVipPrice;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@Tag(name = "码上Offer-商城")
@RestController
@RequestMapping("/api/mall")
@RequiredArgsConstructor
public class MallAppController {

    private final MallTradeService tradeService;
    private final CoMallProductService productService;
    private final CoMallCategoryService categoryService;
    private final CoMallOrderService orderService;
    private final IFdUserService userService;

    @AutoLog(value = "App商品分类")
    @Operation(summary = "上架商品分类")
    @GetMapping("/categories")
    public Result<List<CoMallCategory>> categories() {
        return Result.OK(categoryService.listOnSale());
    }

    @AutoLog(value = "App上架商品")

    @Operation(summary = "上架商品")
    @GetMapping("/products")
    public Result<List<CoMallProduct>> products(@RequestHeader(value = "Authorization", required = false) String authorization,
                                                @RequestParam(required = false) String categoryId) {
        FdUser user = optionalUser(authorization);
        List<CoMallProduct> list = tradeService.listOnSale(categoryId);
        categoryService.fillNames(list);
        for (CoMallProduct item : list) {
            hidePanSecret(item);
            MallVipPrice.fillDisplay(item, user);
            item.setIapType(MallTradeService.iapTypeOf(item));
        }
        return Result.OK(list);
    }

    @AutoLog(value = "App商品详情")

    @Operation(summary = "商品详情")
    @GetMapping("/products/{id}")
    public Result<CoMallProduct> product(@PathVariable String id,
                                         @RequestHeader(value = "Authorization", required = false) String authorization) {
        CoMallProduct product = productService.getById(id);
        if (product == null || product.getStatus() == null || product.getStatus() != 1) {
            return Result.error("商品不存在");
        }
        hidePanSecret(product);
        categoryService.fillNames(java.util.Collections.singletonList(product));
        MallVipPrice.fillDisplay(product, optionalUser(authorization));
        product.setIapType(MallTradeService.iapTypeOf(product));
        return Result.OK(product);
    }

    @AutoLog(value = "App我的积分")

    @Operation(summary = "我的积分")
    @GetMapping("/me")
    public Result<MallMeVO> me(@RequestHeader("Authorization") String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        MallMeVO vo = new MallMeVO();
        vo.setUserId(user.getId() == null ? 0L : user.getId());
        vo.setPoints(user.getPoints() == null ? 0 : user.getPoints());
        vo.setMember(MallVipPrice.isVip(user));
        return Result.OK(vo);
    }

    @AutoLog(value = "App收货地址列表")

    @Operation(summary = "收货地址列表")
    @GetMapping("/addresses")
    public Result<List<CoMallAddress>> addresses(@RequestHeader("Authorization") String authorization) {
        FdUser user = userService.requireActiveUser(authorization);
        return Result.OK(tradeService.listAddress(user.getId()));
    }

    @AutoLog(value = "App保存收货地址")

    @Operation(summary = "保存收货地址")
    @PostMapping("/addresses")
    public Result<CoMallAddress> saveAddress(@RequestHeader("Authorization") String authorization,
                                             @RequestBody CoMallAddress body) {
        FdUser user = userService.requireActiveUser(authorization);
        return Result.OK(tradeService.saveAddress(user, body));
    }

    @AutoLog(value = "App删除收货地址")

    @Operation(summary = "删除收货地址")
    @PostMapping("/addresses/{id}/delete")
    public Result<String> deleteAddress(@RequestHeader("Authorization") String authorization,
                                        @PathVariable String id) {
        FdUser user = userService.requireActiveUser(authorization);
        tradeService.deleteAddress(user, id);
        return Result.OK("已删除");
    }

    @AutoLog(value = "App提交订单")

    @Operation(summary = "提交订单")
    @PostMapping("/orders")
    public Result<CoMallOrder> create(@RequestHeader("Authorization") String authorization,
                                      @RequestBody MallOrderCreateDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        CoMallOrder order = tradeService.createOrder(user, dto);
        log.info("商城下单 orderNo={} status={}", order.getOrderNo(), order.getStatus());
        return Result.OK(order);
    }

    @AutoLog(value = "App我的订单")

    @Operation(summary = "我的订单")
    @GetMapping("/orders")
    public Result<IPage<CoMallOrder>> orders(@RequestHeader("Authorization") String authorization,
                                             @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                             @RequestParam(name = "pageSize", defaultValue = "20") Integer pageSize) {
        FdUser user = userService.requireActiveUser(authorization);
        IPage<CoMallOrder> page = orderService.lambdaQuery()
                .eq(CoMallOrder::getUserId, user.getId())
                .orderByDesc(CoMallOrder::getCreateTime)
                .page(new Page<>(pageNo, pageSize));
        for (CoMallOrder item : page.getRecords()) {
            hidePanIfUnpaid(item);
            tradeService.fillIapMeta(item, null);
        }
        return Result.OK(page);
    }

    @AutoLog(value = "App订单详情")

    @Operation(summary = "订单详情")
    @GetMapping("/orders/{id}")
    public Result<CoMallOrder> order(@RequestHeader("Authorization") String authorization,
                                     @PathVariable String id) {
        FdUser user = userService.requireActiveUser(authorization);
        CoMallOrder order = orderService.getById(id);
        if (order == null || !user.getId().equals(order.getUserId())) {
            return Result.error("订单不存在");
        }
        hidePanIfUnpaid(order);
        tradeService.fillIapMeta(order, null);
        return Result.OK(order);
    }

    @AutoLog(value = "App商城华为支付验单")

    @Operation(summary = "商城华为支付验单")
    @PostMapping("/orders/{id}/iap/verify")
    public Result<CoMallOrder> verifyIap(@RequestHeader("Authorization") String authorization,
                                         @PathVariable String id,
                                         @RequestBody MallIapVerifyDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        CoMallOrder order = tradeService.payByIap(user, id, dto);
        hidePanIfUnpaid(order);
        log.info("商城 IAP 验单 orderNo={} status={}", order.getOrderNo(), order.getStatus());
        return Result.OK(order);
    }

    @AutoLog(value = "App商城华为支付恢复验单")

    @Operation(summary = "商城华为支付恢复验单")
    @PostMapping("/iap/verify")
    public Result<CoMallOrder> verifyIapRestore(@RequestHeader("Authorization") String authorization,
                                                @RequestBody MallIapVerifyDTO dto) {
        FdUser user = userService.requireActiveUser(authorization);
        CoMallOrder order = tradeService.payByIapRestore(user, dto);
        hidePanIfUnpaid(order);
        log.info("商城 IAP 恢复 orderNo={} status={}", order.getOrderNo(), order.getStatus());
        return Result.OK(order);
    }

    @AutoLog(value = "App取消订单")

    @Operation(summary = "取消订单")
    @PostMapping("/orders/{id}/cancel")
    public Result<CoMallOrder> cancel(@RequestHeader("Authorization") String authorization,
                                      @PathVariable String id) {
        FdUser user = userService.requireActiveUser(authorization);
        return Result.OK(tradeService.cancel(user, id));
    }

    @AutoLog(value = "App确认收货")

    @Operation(summary = "确认收货")
    @PostMapping("/orders/{id}/confirm")
    public Result<CoMallOrder> confirm(@RequestHeader("Authorization") String authorization,
                                       @PathVariable String id) {
        FdUser user = userService.requireActiveUser(authorization);
        return Result.OK(tradeService.confirmReceive(user, id));
    }

    private FdUser optionalUser(String authorization) {
        if (StringUtils.isBlank(authorization)) {
            return null;
        }
        try {
            return userService.requireActiveUser(authorization);
        } catch (Exception e) {
            return null;
        }
    }

    private void hidePanSecret(CoMallProduct product) {
        if (product == null) {
            return;
        }
        product.setPanUrl(null);
        product.setPanCode(null);
    }

    private void hidePanIfUnpaid(CoMallOrder order) {
        if (order == null || MallTradeService.RECEIVED.equals(order.getStatus())) {
            return;
        }
        order.setPanUrl(null);
        order.setPanCode(null);
    }
}
