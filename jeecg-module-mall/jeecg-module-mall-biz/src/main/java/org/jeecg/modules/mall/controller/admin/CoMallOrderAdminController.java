package org.jeecg.modules.mall.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.modules.mall.dto.MallShipDTO;
import org.jeecg.modules.mall.entity.CoMallOrder;
import org.jeecg.modules.mall.service.CoMallOrderService;
import org.jeecg.modules.mall.service.MallTradeService;
import org.jeecg.modules.mall.service.MallUserViewService;
import org.jeecg.common.system.query.QueryGenerator;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@Tag(name = "码上Offer-商城订单")
@RestController
@RequestMapping("/mianshi/mallOrder")
@RequiredArgsConstructor
public class CoMallOrderAdminController {

    private final CoMallOrderService service;
    private final MallTradeService tradeService;
    private final MallUserViewService userViewService;

    @Operation(summary = "商城订单-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoMallOrder>> list(CoMallOrder query,
                                           @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                           @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                           HttpServletRequest req) {
        QueryWrapper<CoMallOrder> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        String nickname = req.getParameter("userNickname");
        if (nickname != null && !nickname.isBlank()) {
            List<Long> userIds = userViewService.userIdsByNickname(nickname);
            if (userIds.isEmpty()) {
                qw.eq("user_id", -1L);
            } else {
                qw.in("user_id", userIds);
            }
        }
        qw.orderByDesc("create_time");
        IPage<CoMallOrder> page = service.page(new Page<>(pageNo, pageSize), qw);
        userViewService.fillNickname(page.getRecords(), CoMallOrder::getUserId, CoMallOrder::setNickname);
        return Result.OK(page);
    }

    @Operation(summary = "商城订单-详情")
    @GetMapping("/queryById")
    public Result<CoMallOrder> queryById(@RequestParam String id) {
        CoMallOrder entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @AutoLog(value = "商城订单-确认收款")
    @Operation(summary = "商城订单-确认收款")
    @PostMapping("/markPaid")
    public Result<CoMallOrder> markPaid(@RequestParam String id,
                                        @RequestParam(required = false) String remark) {
        return Result.OK(tradeService.markPaid(id, remark));
    }

    @AutoLog(value = "商城订单-发货")
    @Operation(summary = "商城订单-发货")
    @PostMapping("/ship")
    public Result<CoMallOrder> ship(@RequestParam String id, @RequestBody(required = false) MallShipDTO dto) {
        return Result.OK(tradeService.ship(id, dto));
    }

    @AutoLog(value = "商城订单-关闭")
    @Operation(summary = "商城订单-关闭")
    @PostMapping("/cancel")
    public Result<CoMallOrder> cancel(@RequestParam String id,
                                      @RequestParam(required = false) String remark) {
        return Result.OK(tradeService.adminCancel(id, remark));
    }
}
