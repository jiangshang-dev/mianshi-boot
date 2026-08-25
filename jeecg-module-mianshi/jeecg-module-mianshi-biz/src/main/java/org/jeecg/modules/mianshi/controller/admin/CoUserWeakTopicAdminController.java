package org.jeecg.modules.mianshi.controller.admin;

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
import org.jeecg.modules.mianshi.entity.CoUserWeakTopic;
import org.jeecg.modules.mianshi.service.CoUserWeakTopicService;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;

import java.util.Arrays;

@Slf4j
@Tag(name = "码上Offer-薄弱知识点")
@RestController
@RequestMapping("/mianshi/weakTopic")
public class CoUserWeakTopicAdminController extends JeecgController<CoUserWeakTopic, CoUserWeakTopicService> {

    @Operation(summary = "薄弱知识点-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoUserWeakTopic>> list(CoUserWeakTopic query,
                                    @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                    @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                    HttpServletRequest req) {
        QueryWrapper<CoUserWeakTopic> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "薄弱知识点-添加")
    @Operation(summary = "薄弱知识点-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoUserWeakTopic entity) {
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "薄弱知识点-编辑")
    @Operation(summary = "薄弱知识点-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoUserWeakTopic entity) {
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "薄弱知识点-删除")
    @Operation(summary = "薄弱知识点-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "薄弱知识点-批量删除")
    @Operation(summary = "薄弱知识点-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "薄弱知识点-详情")
    @GetMapping("/queryById")
    public Result<CoUserWeakTopic> queryById(@RequestParam String id) {
        CoUserWeakTopic entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }

    @RequestMapping("/exportXls")
    public ModelAndView exportXls(HttpServletRequest request, CoUserWeakTopic query) {
        return super.exportXls(request, query, CoUserWeakTopic.class, "薄弱知识点");
    }

    @RequestMapping(value = "/importExcel", method = RequestMethod.POST)
    public Result<?> importExcel(HttpServletRequest request, HttpServletResponse response) {
        return super.importExcel(request, response, CoUserWeakTopic.class);
    }
}
