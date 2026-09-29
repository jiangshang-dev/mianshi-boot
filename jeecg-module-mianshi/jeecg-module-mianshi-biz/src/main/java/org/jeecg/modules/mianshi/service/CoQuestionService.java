package org.jeecg.modules.mianshi.service;

import cn.hutool.json.JSONUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.annotation.Resource;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.mianshi.entity.CoCategory;
import org.jeecg.modules.mianshi.entity.CoQuestion;
import org.jeecg.modules.mianshi.mapper.CoQuestionMapper;
import org.jeecg.modules.mianshi.util.MianshiJsonUtil;
import org.jeecg.modules.mianshi.vo.QuestionAppVo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.jeecg.common.constant.RedisConstant.QUESTION_DETAIL;

@Service
public class CoQuestionService extends ServiceImpl<CoQuestionMapper, CoQuestion> {

    @Resource
    private RedisUtil redisUtil;
    @Autowired
    private CoCategoryService categoryService;

    public List<QuestionAppVo> listHot(int limit) {
        int size = limit <= 0 ? 8 : Math.min(limit, 50);
        List<CoQuestion> list = new java.util.ArrayList<>(list(new LambdaQueryWrapper<CoQuestion>()
                .eq(CoQuestion::getStatus, 1)
                .eq(CoQuestion::getHot, 1)
                .orderByDesc(CoQuestion::getViewCount)
                .orderByDesc(CoQuestion::getCreateTime)
                .last("LIMIT " + size)));
        if (list.size() < size) {
            List<String> ids = list.stream().map(CoQuestion::getId).collect(Collectors.toList());
            LambdaQueryWrapper<CoQuestion> extra = new LambdaQueryWrapper<CoQuestion>()
                    .eq(CoQuestion::getStatus, 1);
            if (!ids.isEmpty()) {
                extra.notIn(CoQuestion::getId, ids);
            }
            extra.orderByDesc(CoQuestion::getHot)
                    .orderByDesc(CoQuestion::getViewCount)
                    .orderByDesc(CoQuestion::getCreateTime)
                    .last("LIMIT " + (size - list.size()));
            list.addAll(list(extra));
        }
        return list.stream().map(this::toVo).collect(Collectors.toList());
    }

    public List<QuestionAppVo> listByCategory(String categoryId) {
        List<String> ids = categoryService.listSelfAndChildIds(categoryId);
        LambdaQueryWrapper<CoQuestion> qw = new LambdaQueryWrapper<CoQuestion>()
                .eq(CoQuestion::getStatus, 1)
                .in(CoQuestion::getCategoryId, ids)
                .orderByDesc(CoQuestion::getHot)
                .orderByDesc(CoQuestion::getViewCount);
        return list(qw).stream().map(this::toVo).collect(Collectors.toList());
    }

    /**
     * App 题库分页：categoryId 为空或 recommend 时按热度浏览量排序；支持难度筛选
     */
    public IPage<QuestionAppVo> pageForApp(String categoryId, String difficulty, Integer pageNo, Integer pageSize) {
        int no = pageNo == null || pageNo < 1 ? 1 : pageNo;
        int size = pageSize == null || pageSize < 1 ? 30 : Math.min(pageSize, 50);
        LambdaQueryWrapper<CoQuestion> qw = new LambdaQueryWrapper<CoQuestion>()
                .eq(CoQuestion::getStatus, 1);
        if (StringUtils.isNotBlank(categoryId) && !"recommend".equalsIgnoreCase(categoryId)) {
            List<String> ids = categoryService.listSelfAndChildIds(categoryId);
            if (ids.isEmpty()) {
                return new Page<>(no, size);
            }
            qw.in(CoQuestion::getCategoryId, ids);
        }
        if (StringUtils.isNotBlank(difficulty) && !"all".equalsIgnoreCase(difficulty)) {
            qw.eq(CoQuestion::getDifficulty, difficulty.trim());
        }
        qw.orderByDesc(CoQuestion::getHot).orderByDesc(CoQuestion::getViewCount).orderByDesc(CoQuestion::getCreateTime);
        IPage<CoQuestion> page = page(new Page<>(no, size), qw);
        Page<QuestionAppVo> out = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        out.setRecords(page.getRecords().stream().map(this::toVo).collect(Collectors.toList()));
        return out;
    }

    public QuestionAppVo getDetail(String id) {
        String key = QUESTION_DETAIL + id;
        // 查询缓存
        Object question = redisUtil.get(key);
        if (question == null) {
            CoQuestion q = getByIdOrNull(id);
            if (q == null) {
                // 防止缓存穿透，设置过期时间为10秒，缓存空值
                redisUtil.set(key, "", 10);
                return null;
            }
            q.setViewCount((q.getViewCount() == null ? 0 : q.getViewCount()) + 1);
            updateById(q);
            // 更新redis
            redisUtil.set(key, JSONUtil.toJsonStr(toVo(q)));
            return toVo(q);
        } else {
            if (question.equals("")) {
                return null;
            }
            return JSONUtil.toBean(question.toString(), QuestionAppVo.class);
        }
    }

    public List<QuestionAppVo> search(String keyword) {
        if (StringUtils.isBlank(keyword)) {
            return List.of();
        }
        String q = keyword.trim();
        List<CoQuestion> list = list(new LambdaQueryWrapper<CoQuestion>()
                .eq(CoQuestion::getStatus, 1)
                .and(w -> w.like(CoQuestion::getTitle, q)
                        .or()
                        .like(CoQuestion::getContent, q)
                        .or()
                        .like(CoQuestion::getTags, q))
                .orderByDesc(CoQuestion::getHot)
                .last("LIMIT 50"));
        return list.stream().map(this::toVo).collect(Collectors.toList());
    }

    public CoQuestion getByIdOrNull(String id) {
        if (StringUtils.isBlank(id)) {
            return null;
        }
        return getOne(new LambdaQueryWrapper<CoQuestion>()
                .eq(CoQuestion::getId, id)
                .eq(CoQuestion::getStatus, 1), false);
    }

    public void fillCategoryMeta(CoQuestion record) {
        if (record != null) {
            fillCategoryMeta(List.of(record));
        }
    }

    public void fillCategoryMeta(List<CoQuestion> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<String> ids = records.stream()
                .map(CoQuestion::getCategoryId)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        if (ids.isEmpty()) {
            return;
        }
        Map<String, CoCategory> map = categoryService.listByIds(ids).stream()
                .collect(Collectors.toMap(CoCategory::getId, c -> c, (a, b) -> a));
        for (CoQuestion question : records) {
            CoCategory category = map.get(question.getCategoryId());
            if (category != null) {
                question.setCategoryGroup(category.getGroupName());
                if (StringUtils.isBlank(question.getCategoryName())) {
                    question.setCategoryName(category.getName());
                }
            }
        }
    }

    private QuestionAppVo toVo(CoQuestion q) {
        QuestionAppVo vo = new QuestionAppVo();
        vo.setId(q.getId());
        vo.setTitle(q.getTitle());
        vo.setCategoryId(q.getCategoryId());
        vo.setCategoryName(q.getCategoryName());
        vo.setTags(MianshiJsonUtil.parseStringList(q.getTags()));
        vo.setDifficulty(StringUtils.defaultIfBlank(q.getDifficulty(), "中级"));
        vo.setHot(q.getHot() != null && q.getHot() == 1);
        vo.setAnswer(q.getContent());
        vo.setInterviewAnswer(q.getInterviewAnswer());
        vo.setKnowledgePoints(MianshiJsonUtil.parseStringList(q.getKnowledgePoints()));
        vo.setBilibiliUrls(MianshiJsonUtil.parseStringList(q.getBilibiliUrls()));
        vo.setViewCount(q.getViewCount() == null ? 0 : q.getViewCount());
        return vo;
    }
}
