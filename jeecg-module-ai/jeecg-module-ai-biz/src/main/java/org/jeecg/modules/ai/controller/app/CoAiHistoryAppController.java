package org.jeecg.modules.ai.controller.app;

import lombok.RequiredArgsConstructor;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.ai.service.CoAiHistoryService;
import org.jeecg.modules.ai.vo.AiMessageAppVo;
import org.jeecg.modules.ai.vo.AiSessionAppVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/ai")
@RequiredArgsConstructor
public class CoAiHistoryAppController {

    private final CoAiHistoryService historyService;

    @AutoLog(value = "AppAI-会话列表")
    @GetMapping("/sessions")
    public Result<List<AiSessionAppVo>> sessions(@RequestParam String userId,
                                                 @RequestParam(required = false) String scene) {
        if (StringUtils.isBlank(userId)) {
            return Result.error("请先登录");
        }
        return Result.OK(historyService.listSessions(userId, scene));
    }

    @AutoLog(value = "AppAI-会话消息")
    @GetMapping("/sessions/{id}/messages")
    public Result<List<AiMessageAppVo>> messages(@PathVariable String id,
                                                 @RequestParam String userId) {
        if (StringUtils.isBlank(userId)) {
            return Result.error("请先登录");
        }
        return Result.OK(historyService.listMessages(userId, id));
    }
}
