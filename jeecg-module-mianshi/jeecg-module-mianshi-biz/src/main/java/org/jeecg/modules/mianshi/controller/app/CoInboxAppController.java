package org.jeecg.modules.mianshi.controller.app;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.service.CoInboxService;
import org.jeecg.modules.mianshi.vo.CoInboxItemVo;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inbox")
@RequiredArgsConstructor
public class CoInboxAppController {

    private final CoInboxService inboxService;

    @GetMapping("/list")
    public Result<List<CoInboxItemVo>> list(@RequestParam String userId) {
        if (StringUtils.isBlank(userId)) {
            return Result.error("请先登录");
        }
        return Result.OK(inboxService.listForUser(userId));
    }

    @GetMapping("/unreadCount")
    public Result<Integer> unreadCount(@RequestParam String userId) {
        if (StringUtils.isBlank(userId)) {
            return Result.OK(0);
        }
        return Result.OK(inboxService.unreadCount(userId));
    }

    @PostMapping("/read")
    public Result<String> read(@RequestBody Map<String, String> body) {
        String userId = body == null ? "" : body.get("userId");
        String id = body == null ? "" : body.get("id");
        inboxService.markRead(userId, id);
        return Result.OK("ok");
    }

    @PostMapping("/readAll")
    public Result<String> readAll(@RequestBody Map<String, String> body) {
        String userId = body == null ? "" : body.get("userId");
        inboxService.markAllRead(userId);
        return Result.OK("ok");
    }
}
