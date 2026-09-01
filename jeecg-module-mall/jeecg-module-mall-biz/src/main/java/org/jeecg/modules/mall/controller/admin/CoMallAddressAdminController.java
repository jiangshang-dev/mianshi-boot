package org.jeecg.modules.mall.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.mall.entity.CoMallAddress;
import org.jeecg.modules.mall.service.CoMallAddressService;
import org.jeecg.modules.mall.service.MallTradeService;
import org.jeecg.modules.mall.service.MallUserViewService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@Tag(name = "码上Offer-收货地址")
@RestController
@RequestMapping("/mianshi/mallAddress")
public class CoMallAddressAdminController {

    private final CoMallAddressService service;
    private final MallUserViewService userViewService;
    private final MallTradeService tradeService;

    public CoMallAddressAdminController(CoMallAddressService service,
                                        MallUserViewService userViewService,
                                        MallTradeService tradeService) {
        this.service = service;
        this.userViewService = userViewService;
        this.tradeService = tradeService;
    }

    @Operation(summary = "收货地址-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoMallAddress>> list(CoMallAddress query,
                                             @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                             @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                             HttpServletRequest req) {
        QueryWrapper<CoMallAddress> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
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
        IPage<CoMallAddress> page = service.page(new Page<>(pageNo, pageSize), qw);
        userViewService.fillNickname(page.getRecords(), CoMallAddress::getUserId, CoMallAddress::setNickname);
        return Result.OK(page);
    }

    @AutoLog(value = "收货地址-添加")
    @Operation(summary = "收货地址-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoMallAddress entity) {
        if (entity != null) {
            entity.setId(null);
        }
        CoMallAddress saved = tradeService.saveAddressAdmin(entity);
        log.info("后台新增收货地址 id={} userId={}", saved.getId(), saved.getUserId());
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "收货地址-编辑")
    @Operation(summary = "收货地址-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoMallAddress entity) {
        tradeService.saveAddressAdmin(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "收货地址-删除")
    @Operation(summary = "收货地址-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        tradeService.deleteAddressAdmin(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "收货地址-批量删除")
    @Operation(summary = "收货地址-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        if (StringUtils.isBlank(ids)) {
            return Result.error("请选择要删除的地址");
        }
        for (String id : ids.split(",")) {
            if (StringUtils.isNotBlank(id)) {
                tradeService.deleteAddressAdmin(id.trim());
            }
        }
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "收货地址-详情")
    @GetMapping("/queryById")
    public Result<CoMallAddress> queryById(@RequestParam String id) {
        CoMallAddress entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        userViewService.fillNickname(List.of(entity), CoMallAddress::getUserId, CoMallAddress::setNickname);
        return Result.OK(entity);
    }
}
