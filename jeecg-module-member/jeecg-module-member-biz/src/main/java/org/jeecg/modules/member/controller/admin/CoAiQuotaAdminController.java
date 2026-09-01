package org.jeecg.modules.member.controller.admin;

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
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.member.entity.CoAiQuotaRule;
import org.jeecg.modules.member.service.CoAiQuotaRuleService;
import org.jeecg.modules.member.util.MemberIds;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Date;

@Slf4j
@Tag(name = "码上Offer-AI额度")
@RestController
@RequestMapping("/mianshi/aiQuota")
public class CoAiQuotaAdminController extends JeecgController<CoAiQuotaRule, CoAiQuotaRuleService> {

    @Operation(summary = "AI额度-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoAiQuotaRule>> list(CoAiQuotaRule query,
                                             @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                             @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                             HttpServletRequest req) {
        QueryWrapper<CoAiQuotaRule> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "AI额度-添加")
    @Operation(summary = "AI额度-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoAiQuotaRule entity) {
        fillDefaults(entity, true);
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "AI额度-编辑")
    @Operation(summary = "AI额度-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoAiQuotaRule entity) {
        fillDefaults(entity, false);
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "AI额度-删除")
    @Operation(summary = "AI额度-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "AI额度-批量删除")
    @Operation(summary = "AI额度-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "AI额度-详情")
    @GetMapping("/queryById")
    public Result<CoAiQuotaRule> queryById(@RequestParam String id) {
        CoAiQuotaRule entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    private void fillDefaults(CoAiQuotaRule entity, boolean isAdd) {
        if (isAdd && StringUtils.isBlank(entity.getId())) {
            entity.setId(MemberIds.snowflake());
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        if (StringUtils.isBlank(entity.getPeriodType())) {
            entity.setPeriodType("day");
        }
        Date now = new Date();
        if (isAdd) {
            entity.setCreateTime(now);
        }
        entity.setUpdateTime(now);
    }
}
