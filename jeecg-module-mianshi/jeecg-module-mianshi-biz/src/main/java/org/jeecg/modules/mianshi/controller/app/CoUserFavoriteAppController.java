package org.jeecg.modules.mianshi.controller.app;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.jeecg.common.aspect.annotation.AutoLog;
import io.swagger.v3.oas.annotations.Operation;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.mianshi.entity.CoUserFavorite;
import org.jeecg.modules.mianshi.service.CoUserFavoriteService;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.jeecg.modules.mianshi.vo.FavoriteToggleRequest;
import org.jeecg.modules.mianshi.vo.FavoriteToggleVo;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class CoUserFavoriteAppController {

    private final CoUserFavoriteService favoriteService;

    @AutoLog(value = "App收藏题目列表")

    @Operation(summary = "收藏题目列表")
    @GetMapping
    public Result<List<CoUserFavorite>> list(@RequestParam String userId) {
        if (StringUtils.isBlank(userId)) {
            return Result.error("请先登录");
        }
        return Result.OK(favoriteService.list(new LambdaQueryWrapper<CoUserFavorite>()
                .eq(CoUserFavorite::getUserId, userId)
                .orderByDesc(CoUserFavorite::getCreateTime)));
    }

    @AutoLog(value = "App收藏题目")

    @Operation(summary = "收藏题目")
    @PostMapping
    public Result<FavoriteToggleVo> add(@RequestBody FavoriteToggleRequest req) {
        if (req == null || StringUtils.isBlank(req.getUserId()) || StringUtils.isBlank(req.getQuestionId())) {
            return Result.error("请先登录");
        }
        CoUserFavorite existing = findOne(req.getUserId(), req.getQuestionId());
        if (existing == null) {
            CoUserFavorite row = new CoUserFavorite();
            row.setId(MianshiIds.snowflake());
            row.setUserId(req.getUserId());
            row.setQuestionId(req.getQuestionId());
            row.setQuestionTitle(StringUtils.defaultString(req.getQuestionTitle()));
            favoriteService.save(row);
        }
        return Result.OK(vo(true, req.getQuestionId()));
    }

    @AutoLog(value = "App取消收藏题目")

    @Operation(summary = "取消收藏题目")
    @DeleteMapping
    public Result<FavoriteToggleVo> remove(@RequestParam String userId, @RequestParam String questionId) {
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(questionId)) {
            return Result.error("请先登录");
        }
        favoriteService.remove(new LambdaQueryWrapper<CoUserFavorite>()
                .eq(CoUserFavorite::getUserId, userId)
                .eq(CoUserFavorite::getQuestionId, questionId));
        return Result.OK(vo(false, questionId));
    }

    @AutoLog(value = "App切换题目收藏")

    @Operation(summary = "切换题目收藏")
    @PostMapping("/toggle")
    public Result<FavoriteToggleVo> toggle(@RequestBody FavoriteToggleRequest req) {
        if (req == null || StringUtils.isBlank(req.getUserId()) || StringUtils.isBlank(req.getQuestionId())) {
            return Result.error("请先登录");
        }
        CoUserFavorite existing = findOne(req.getUserId(), req.getQuestionId());
        if (existing != null) {
            favoriteService.removeById(existing.getId());
            return Result.OK(vo(false, req.getQuestionId()));
        }
        CoUserFavorite row = new CoUserFavorite();
        row.setId(MianshiIds.snowflake());
        row.setUserId(req.getUserId());
        row.setQuestionId(req.getQuestionId());
        row.setQuestionTitle(StringUtils.defaultString(req.getQuestionTitle()));
        favoriteService.save(row);
        return Result.OK(vo(true, req.getQuestionId()));
    }

    private CoUserFavorite findOne(String userId, String questionId) {
        return favoriteService.getOne(new LambdaQueryWrapper<CoUserFavorite>()
                .eq(CoUserFavorite::getUserId, userId)
                .eq(CoUserFavorite::getQuestionId, questionId), false);
    }

    private static FavoriteToggleVo vo(boolean favorited, String questionId) {
        FavoriteToggleVo result = new FavoriteToggleVo();
        result.setFavorited(favorited);
        result.setQuestionId(questionId);
        return result;
    }
}
