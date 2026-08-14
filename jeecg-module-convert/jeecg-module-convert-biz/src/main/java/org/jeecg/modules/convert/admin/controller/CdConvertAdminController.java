package org.jeecg.modules.convert.admin.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.convert.entity.CdConvertTask;
import org.jeecg.modules.convert.service.impl.CdConvertServiceImpl;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "导入导出-管理端")
@RestController
@RequestMapping("/sys/cd/convert")
public class CdConvertAdminController {

    @Resource
    private CdConvertServiceImpl convertService;

    @GetMapping("/list")
    public Result<IPage<CdConvertTask>> list(@RequestParam(required = false) String userId,
                                             @RequestParam(defaultValue = "1") Integer pageNo,
                                             @RequestParam(defaultValue = "10") Integer pageSize) {
        return Result.OK(convertService.page(userId, pageNo, pageSize));
    }
}
