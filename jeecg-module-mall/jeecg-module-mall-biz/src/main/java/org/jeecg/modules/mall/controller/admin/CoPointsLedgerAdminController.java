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
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.mall.dto.PointsAdjustDTO;
import org.jeecg.modules.mall.entity.CoPointsLedger;
import org.jeecg.modules.mall.service.CoPointsLedgerService;
import org.jeecg.modules.mall.service.MallTradeService;
import org.jeecg.modules.mall.service.MallUserViewService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@Slf4j
@Tag(name = "码上Offer-积分流水")
@RestController
@RequestMapping("/mianshi/pointsLedger")
@RequiredArgsConstructor
public class CoPointsLedgerAdminController {

    private final CoPointsLedgerService service;
    private final MallTradeService tradeService;
    private final MallUserViewService userViewService;

    @Operation(summary = "积分流水-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoPointsLedger>> list(CoPointsLedger query,
                                              @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                              @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                              HttpServletRequest req) {
        QueryWrapper<CoPointsLedger> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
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
        IPage<CoPointsLedger> page = service.page(new Page<>(pageNo, pageSize), qw);
        userViewService.fillNickname(page.getRecords(), CoPointsLedger::getUserId, CoPointsLedger::setNickname);
        return Result.OK(page);
    }

    @AutoLog(value = "积分流水-调账")
    @Operation(summary = "积分流水-后台调账")
    @PostMapping("/adjust")
    public Result<String> adjust(@RequestBody PointsAdjustDTO dto) {
        tradeService.adjustPoints(dto);
        return Result.OK("调账成功!");
    }
}
