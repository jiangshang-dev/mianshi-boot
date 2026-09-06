package org.jeecg.modules.user.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import org.jeecg.common.aspect.annotation.AutoLog;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.util.IpUtils;
import org.jeecg.modules.user.dto.ContentReportSubmitDTO;
import org.jeecg.modules.user.service.CoContentReportService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-内容举报")
@RestController
@RequestMapping("/api/content-reports")
@RequiredArgsConstructor
public class ContentReportAppController {

    private final CoContentReportService contentReportService;

    @AutoLog(value = "App提交内容举报")

    @Operation(summary = "提交内容举报")
    @PostMapping
    public Result<String> submit(@RequestHeader("Authorization") String authorization,
                                 @RequestBody ContentReportSubmitDTO dto,
                                 HttpServletRequest request) {
        contentReportService.submit(authorization, dto, IpUtils.getIpAddr(request));
        return Result.OK("ok");
    }
}
