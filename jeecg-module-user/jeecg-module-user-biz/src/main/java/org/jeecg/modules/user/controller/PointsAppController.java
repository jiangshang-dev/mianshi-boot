package org.jeecg.modules.user.controller;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.user.service.PointsAppService;
import org.jeecg.modules.user.vo.CheckinResultVO;
import org.jeecg.modules.user.vo.PointsMeVO;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-积分签到")
@RestController
@RequestMapping("/api/points")
@RequiredArgsConstructor
public class PointsAppController {

    private final PointsAppService pointsAppService;

    @AutoLog(value = "App积分、签到与奖励规则")

    @Operation(summary = "积分、签到与奖励规则")
    @GetMapping("/me")
    public Result<PointsMeVO> me(@RequestHeader("Authorization") String authorization) {
        return Result.ok(pointsAppService.me(authorization));
    }

    @AutoLog(value = "App每日签到")

    @Operation(summary = "每日签到")
    @PostMapping("/checkin")
    public Result<CheckinResultVO> checkin(@RequestHeader("Authorization") String authorization) {
        CheckinResultVO vo = pointsAppService.checkin(authorization);
        log.info("签到 already={} awarded={} streak={}", vo.isAlready(), vo.getAwarded(), vo.getStreak());
        return Result.ok(vo);
    }
}
