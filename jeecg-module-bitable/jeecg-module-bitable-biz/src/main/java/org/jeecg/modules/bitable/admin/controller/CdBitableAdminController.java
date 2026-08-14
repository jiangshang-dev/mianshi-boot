package org.jeecg.modules.bitable.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.bitable.entity.CdBitable;
import org.jeecg.modules.bitable.mapper.CdBitableMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "多维表格-管理端")
@RestController
@RequestMapping("/sys/cd/bitable")
public class CdBitableAdminController {

    @Resource
    private CdBitableMapper bitableMapper;

    @GetMapping("/list")
    public Result<IPage<CdBitable>> list(CdBitable query,
                                         @RequestParam(defaultValue = "1") Integer pageNo,
                                         @RequestParam(defaultValue = "10") Integer pageSize,
                                         HttpServletRequest req) {
        QueryWrapper<CdBitable> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByDesc("create_time");
        return Result.OK(bitableMapper.selectPage(new Page<>(pageNo, pageSize), qw));
    }
}
