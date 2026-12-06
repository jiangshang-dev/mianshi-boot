package org.jeecg.modules.video.controller.admin;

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
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.video.entity.CoVideo;
import org.jeecg.modules.video.service.ICoVideoService;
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
@Tag(name = "码上Offer-视频管理")
@RestController
@RequestMapping("/mianshi/video")
public class CoVideoAdminController extends JeecgController<CoVideo, ICoVideoService> {

    @Operation(summary = "视频-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoVideo>> list(CoVideo query,
                                       @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                       @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                       HttpServletRequest req) {
        if (StringUtils.isNotBlank(query.getTitle()) && !query.getTitle().contains("*")) {
            query.setTitle("*" + query.getTitle().trim() + "*");
        }
        QueryWrapper<CoVideo> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        qw.orderByDesc("create_time");
        return Result.OK(service.page(new Page<>(pageNo, pageSize), qw));
    }

    @AutoLog(value = "视频-添加")
    @Operation(summary = "视频-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoVideo entity) {
        Date now = new Date();
        if (StringUtils.isBlank(entity.getId())) {
            entity.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        // 后台直传视频没有归属用户，user_id 为 NOT NULL 时必须给默认值，否则 INSERT 报 "Field 'user_id' doesn't have a default value"
        if (entity.getUserId() == null) {
            entity.setUserId(0L);
        }
        if (entity.getDurationSec() == null) {
            entity.setDurationSec(0);
        }
        if (StringUtils.isBlank(entity.getAuditStatus())) {
            entity.setAuditStatus("APPROVED");
        }
        if (StringUtils.isBlank(entity.getAccessType())) {
            entity.setAccessType("FREE");
        }
        if (entity.getViewCount() == null) entity.setViewCount(0);
        if (entity.getLikeCount() == null) entity.setLikeCount(0);
        if (entity.getDislikeCount() == null) entity.setDislikeCount(0);
        if (entity.getShowLikeDislike() == null) entity.setShowLikeDislike(1);
        if (entity.getCommentCount() == null) entity.setCommentCount(0);
        entity.setCreateTime(now);
        entity.setUpdateTime(now);
        if (entity.getPublishTime() == null) {
            entity.setPublishTime(now);
        }
        service.save(entity);
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "视频-编辑")
    @Operation(summary = "视频-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoVideo entity) {
        entity.setUpdateTime(new Date());
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "视频-删除")
    @Operation(summary = "视频-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "视频-批量删除")
    @Operation(summary = "视频-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "视频-详情")
    @GetMapping("/queryById")
    public Result<CoVideo> queryById(@RequestParam String id) {
        CoVideo entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        return Result.OK(entity);
    }
}
