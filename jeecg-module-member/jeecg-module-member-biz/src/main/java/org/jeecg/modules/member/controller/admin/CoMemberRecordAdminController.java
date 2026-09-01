package org.jeecg.modules.member.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.member.dto.MemberGiftDTO;
import org.jeecg.modules.member.entity.CoMemberPlan;
import org.jeecg.modules.member.entity.CoMemberRecord;
import org.jeecg.modules.member.service.CoMemberRecordService;
import org.jeecg.modules.member.service.MemberEntitlementService;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@Tag(name = "码上Offer-开通记录")
@RestController
@RequestMapping("/mianshi/memberRecord")
@RequiredArgsConstructor
public class CoMemberRecordAdminController {

    private final CoMemberRecordService service;
    private final MemberEntitlementService entitlementService;
    private final IFdUserService userService;

    @Operation(summary = "开通记录-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoMemberRecord>> list(CoMemberRecord query,
                                              @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                              @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                              HttpServletRequest req) {
        QueryWrapper<CoMemberRecord> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "开通记录-后台赠送")
    @Operation(summary = "后台赠送会员")
    @PostMapping("/gift")
    public Result<String> gift(@RequestBody MemberGiftDTO dto) {
        if (dto == null || dto.getUserId() == null || StringUtils.isBlank(dto.getPlanCode())) {
            throw new JeecgBootException("用户和套餐不能为空");
        }
        FdUser user = userService.getUserById(dto.getUserId());
        if (user == null) {
            throw new JeecgBootException("用户不存在");
        }
        CoMemberPlan plan = entitlementService.findPlanByCode(dto.getPlanCode());
        if (plan == null) {
            throw new JeecgBootException("套餐不存在");
        }
        entitlementService.grant(user, plan, "admin_gift", null, dto.getRemark());
        log.info("后台赠送会员 userId={} plan={}", dto.getUserId(), dto.getPlanCode());
        return Result.OK("赠送成功!");
    }
}
