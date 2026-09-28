package org.jeecg.modules.ai.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.ai.entity.CoAiChatSession;
import org.jeecg.modules.ai.service.CoAiChatSessionService;
import org.jeecg.modules.ai.service.CoAiHistoryService;
import org.jeecg.modules.ai.vo.AiMessageAppVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;
import java.util.List;

@Slf4j
@Tag(name = "码上Offer-AI会话")
@RestController
@RequestMapping("/mianshi/aiSession")
public class CoAiChatSessionAdminController extends JeecgController<CoAiChatSession, CoAiChatSessionService> {

    @Autowired
    private CoAiHistoryService historyService;

    @Operation(summary = "AI会话-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoAiChatSession>> list(CoAiChatSession query,
                                               @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                               @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                               HttpServletRequest req) {
        String scene = query.getScene();
        String username = query.getUsername();
        query.setScene(null);
        query.setUsername(null);
        query.setUserId(null);
        QueryWrapper<CoAiChatSession> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        if ("interview".equals(scene)) {
            qw.eq("question_id", "interview");
        } else if ("listen".equals(scene)) {
            qw.eq("question_id", "listen");
        } else if ("chat".equals(scene)) {
            qw.notIn("question_id", "interview", "listen");
        }
        if (org.apache.commons.lang3.StringUtils.isNotBlank(username)) {
            java.util.List<String> ids = service.getBaseMapper().findUserIdsByKeyword(username.trim());
            if (ids == null || ids.isEmpty()) {
                qw.apply("1 = 0");
            } else {
                qw.in("user_id", ids);
            }
        }
        IPage<CoAiChatSession> page = service.page(new Page<>(pageNo, pageSize), qw);
        fillMeta(page.getRecords());
        return Result.OK(page);
    }

    @Operation(summary = "AI会话-对话明细")
    @GetMapping("/messages")
    public Result<List<AiMessageAppVo>> messages(@RequestParam String sessionId) {
        return Result.OK(historyService.listMessages(null, sessionId));
    }

    @AutoLog(value = "AI会话-添加")
    @Operation(summary = "AI会话-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoAiChatSession entity) {
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "AI会话-编辑")
    @Operation(summary = "AI会话-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoAiChatSession entity) {
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "AI会话-删除")
    @Operation(summary = "AI会话-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "AI会话-批量删除")
    @Operation(summary = "AI会话-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "AI会话-详情")
    @GetMapping("/queryById")
    public Result<CoAiChatSession> queryById(@RequestParam String id) {
        CoAiChatSession entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, CoAiChatSession query) {
        return super.exportXls(request, query, CoAiChatSession.class, "AI会话");
    }

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, CoAiChatSession.class);
    }

    private void fillMeta(List<CoAiChatSession> records) {
        if (records == null) {
            return;
        }
        for (CoAiChatSession record : records) {
            record.setScene(CoAiHistoryService.sceneLabel(record.getQuestionId()));
            String name = service.getBaseMapper().findNickname(record.getUserId());
            record.setUsername(org.apache.commons.lang3.StringUtils.defaultIfBlank(name, record.getUserId()));
        }
    }
}
