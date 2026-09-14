package org.jeecg.modules.cs.controller.app;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.util.IpUtils;
import org.jeecg.modules.cs.dto.CsSendDTO;
import org.jeecg.modules.cs.entity.CoCsMessage;
import org.jeecg.modules.cs.entity.CoCsSession;
import org.jeecg.modules.cs.service.CsChatService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "码上Offer-在线客服-用户端")
@RestController
@RequestMapping("/api/cs")
@RequiredArgsConstructor
public class CsAppController {

    private static final String DEVICE_HEADER = "X-Login-Device";

    private final CsChatService chatService;

    @AutoLog(value = "客服-我的会话")
    @Operation(summary = "获取或创建进行中会话")
    @PostMapping("/session/mine")
    public Result<CoCsSession> mine(@RequestHeader("Authorization") String authorization,
                                    @RequestBody(required = false) CsSendDTO dto,
                                    HttpServletRequest request) {
        String source = dto == null ? "pc" : dto.getClientSource();
        return Result.OK(chatService.mineOrCreate(authorization, source, clientIp(request), deviceInfo(request)));
    }

    @AutoLog(value = "客服-消息列表")
    @Operation(summary = "会话消息")
    @GetMapping("/session/{id}/messages")
    public Result<List<CoCsMessage>> messages(@RequestHeader("Authorization") String authorization,
                                              @PathVariable String id,
                                              @RequestParam(defaultValue = "100") Integer limit) {
        List<CoCsMessage> list = chatService.listMessages(id, limit);
        try {
            chatService.markUserRead(authorization, id);
        } catch (Exception ignored) {
        }
        return Result.OK(list);
    }

    @AutoLog(value = "客服-用户发消息")
    @Operation(summary = "用户发送消息")
    @PostMapping("/session/{id}/messages")
    public Result<CoCsMessage> send(@RequestHeader("Authorization") String authorization,
                                    @PathVariable String id,
                                    @RequestBody CsSendDTO dto,
                                    HttpServletRequest request) {
        return Result.OK(chatService.userSend(authorization, id, dto == null ? null : dto.getContent(),
                clientIp(request), deviceInfo(request)));
    }

    @AutoLog(value = "客服-用户关闭")
    @Operation(summary = "用户结束会话")
    @PostMapping("/session/{id}/close")
    public Result<CoCsSession> close(@RequestHeader("Authorization") String authorization,
                                     @PathVariable String id) {
        chatService.markUserRead(authorization, id);
        return Result.OK(chatService.closeSession(id, "user"));
    }

    @Operation(summary = "WebSocket 连接说明")
    @GetMapping("/ws-info")
    public Result<Map<String, String>> wsInfo() {
        Map<String, String> map = new HashMap<>();
        map.put("userPath", "/csSocket/user/{appUserId}");
        map.put("agentPath", "/csSocket/agent/{sysUserId}");
        return Result.OK(map);
    }

    private static String clientIp(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        return StringUtils.trimToEmpty(IpUtils.getIpAddr(request));
    }

    private static String deviceInfo(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        String device = StringUtils.trimToEmpty(request.getHeader(DEVICE_HEADER));
        if (StringUtils.isBlank(device)) {
            device = StringUtils.trimToEmpty(request.getHeader("User-Agent"));
        }
        device = device.replaceAll("[\\r\\n\\t]", " ");
        if (device.length() > 120) {
            return device.substring(0, 120);
        }
        return device;
    }
}
