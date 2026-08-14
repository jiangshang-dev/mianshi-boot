package org.jeecg.modules.docs.admin.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.docs.entity.CdNode;
import org.jeecg.modules.docs.entity.CdSpace;
import org.jeecg.modules.docs.entity.CdTemplate;
import org.jeecg.modules.docs.mapper.CdNodeMapper;
import org.jeecg.modules.docs.mapper.CdSpaceMapper;
import org.jeecg.modules.docs.mapper.CdTemplateMapper;
import org.springframework.web.bind.annotation.*;

/**
 * 管理后台：空间 / 节点 / 模板。
 */
@Tag(name = "云文档-管理端")
@RestController
@RequestMapping("/sys/cd")
public class CdDocsAdminController {

    @Resource
    private CdSpaceMapper spaceMapper;
    @Resource
    private CdNodeMapper nodeMapper;
    @Resource
    private CdTemplateMapper templateMapper;

    @Operation(summary = "空间分页")
    @GetMapping("/space/list")
    public Result<IPage<CdSpace>> spaceList(CdSpace query,
                                            @RequestParam(defaultValue = "1") Integer pageNo,
                                            @RequestParam(defaultValue = "10") Integer pageSize,
                                            HttpServletRequest req) {
        QueryWrapper<CdSpace> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByDesc("create_time");
        return Result.OK(spaceMapper.selectPage(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "编辑空间")
    @RequestMapping(value = "/space/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> spaceEdit(@RequestBody CdSpace space) {
        spaceMapper.updateById(space);
        return Result.OK("编辑成功");
    }

    @AutoLog(value = "删除空间")
    @DeleteMapping("/space/delete")
    public Result<String> spaceDelete(@RequestParam String id) {
        spaceMapper.deleteById(id);
        return Result.OK("删除成功");
    }

    @Operation(summary = "节点分页")
    @GetMapping("/node/list")
    public Result<IPage<CdNode>> nodeList(CdNode query,
                                          @RequestParam(defaultValue = "1") Integer pageNo,
                                          @RequestParam(defaultValue = "10") Integer pageSize,
                                          HttpServletRequest req) {
        QueryWrapper<CdNode> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByDesc("create_time");
        return Result.OK(nodeMapper.selectPage(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "删除节点")
    @DeleteMapping("/node/delete")
    public Result<String> nodeDelete(@RequestParam String id) {
        nodeMapper.deleteById(id);
        return Result.OK("删除成功");
    }

    @Operation(summary = "模板分页")
    @GetMapping("/template/list")
    public Result<IPage<CdTemplate>> tplList(CdTemplate query,
                                             @RequestParam(defaultValue = "1") Integer pageNo,
                                             @RequestParam(defaultValue = "10") Integer pageSize,
                                             HttpServletRequest req) {
        QueryWrapper<CdTemplate> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByAsc("sort_no");
        return Result.OK(templateMapper.selectPage(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "编辑模板")
    @RequestMapping(value = "/template/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> tplEdit(@RequestBody CdTemplate tpl) {
        templateMapper.updateById(tpl);
        return Result.OK("编辑成功");
    }
}
