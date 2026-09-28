package org.jeecg.modules.ai.controller.admin;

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
import org.jeecg.modules.ai.entity.CoListenTurn;
import org.jeecg.modules.ai.service.CoListenTurnService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 只读列表。菜单不写进 SQL，在后台「菜单管理」里手动加，组件路径填 mianshi/listenTurn/index。
 */
@Slf4j
@Tag(name = "码上Offer-AI辅助面试回合")
@RestController
@RequestMapping("/mianshi/listenTurn")
public class CoListenTurnAdminController extends JeecgController<CoListenTurn, CoListenTurnService> {

    @Operation(summary = "AI辅助面试-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoListenTurn>> list(CoListenTurn query,
                                            @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                            HttpServletRequest req) {
        QueryWrapper<CoListenTurn> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByDesc("create_time");
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @Operation(summary = "AI辅助面试-详情")
    @GetMapping("/queryById")
    public Result<CoListenTurn> queryById(@RequestParam String id) {
        CoListenTurn entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }
}
