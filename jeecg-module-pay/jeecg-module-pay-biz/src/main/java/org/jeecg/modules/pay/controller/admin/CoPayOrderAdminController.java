package org.jeecg.modules.pay.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.pay.entity.CoPayOrder;
import org.jeecg.modules.pay.service.CoPayOrderService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-支付订单")
@RestController
@RequestMapping("/mianshi/payOrder")
public class CoPayOrderAdminController extends JeecgController<CoPayOrder, CoPayOrderService> {

    @Operation(summary = "支付订单-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoPayOrder>> list(CoPayOrder query,
                                          @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                          @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                          HttpServletRequest req) {
        QueryWrapper<CoPayOrder> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @Operation(summary = "支付订单-详情")
    @GetMapping("/queryById")
    public Result<CoPayOrder> queryById(@RequestParam String id) {
        CoPayOrder entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }
}
