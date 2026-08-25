package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.entity.CoCategory;
import org.jeecg.modules.mianshi.entity.CoQuestion;
import org.jeecg.modules.mianshi.mapper.CoCategoryMapper;
import org.jeecg.modules.mianshi.mapper.CoQuestionMapper;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.jeecg.modules.mianshi.vo.CategoryVo;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@Service
public class CoCategoryService extends ServiceImpl<CoCategoryMapper, CoCategory> {

    @Autowired
    private CoQuestionMapper questionMapper;

    public List<String> listSelfAndChildIds(String categoryId) {
        List<String> ids = new ArrayList<>();
        ids.add(categoryId);
        return ids;
    }

    public List<String> listIdsByGroup(String groupName) {
        if (StringUtils.isBlank(groupName)) {
            return List.of();
        }
        return list(new LambdaQueryWrapper<CoCategory>()
                .eq(CoCategory::getGroupName, groupName)
                .select(CoCategory::getId))
                .stream()
                .map(CoCategory::getId)
                .collect(Collectors.toList());
    }

    @Transactional(rollbackFor = Exception.class)
    public int remapLetterIds() {
        List<CoCategory> all = list();
        Map<String, String> oldToNew = new LinkedHashMap<>();
        for (CoCategory category : all) {
            if (!MianshiIds.isNumericId(category.getId())) {
                oldToNew.put(category.getId(), MianshiIds.snowflake());
            }
        }
        if (oldToNew.isEmpty()) {
            return 0;
        }
        log.info("分类ID迁移为 Hutool 雪花数字，共 {} 条", oldToNew.size());
        for (CoCategory category : all) {
            String newId = oldToNew.get(category.getId());
            if (newId == null) {
                continue;
            }
            CoCategory copy = new CoCategory();
            BeanUtils.copyProperties(category, copy);
            copy.setId(newId);
            if (StringUtils.isNotBlank(category.getParentId()) && oldToNew.containsKey(category.getParentId())) {
                copy.setParentId(oldToNew.get(category.getParentId()));
            }
            copy.setPath(newId);
            save(copy);
        }
        for (CoCategory category : all) {
            if (oldToNew.containsKey(category.getId())) {
                continue;
            }
            if (oldToNew.containsKey(category.getParentId())) {
                category.setParentId(oldToNew.get(category.getParentId()));
                updateById(category);
            }
        }
        for (Map.Entry<String, String> entry : oldToNew.entrySet()) {
            CoQuestion patch = new CoQuestion();
            patch.setCategoryId(entry.getValue());
            questionMapper.update(patch, new LambdaUpdateWrapper<CoQuestion>()
                    .eq(CoQuestion::getCategoryId, entry.getKey()));
        }
        removeByIds(oldToNew.keySet());
        return oldToNew.size();
    }

    public List<CategoryVo> listAppCategories() {
        List<CoCategory> all = list(new LambdaQueryWrapper<CoCategory>()
                .eq(CoCategory::getStatus, 1)
                .orderByAsc(CoCategory::getGroupName)
                .orderByAsc(CoCategory::getOrderNum)
                .orderByAsc(CoCategory::getName));
        Map<String, Integer> counts = countEnabledQuestions();
        return all.stream().map(c -> toFlatVo(c, counts)).collect(Collectors.toList());
    }

    public void fillArticleCounts(List<CoCategory> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        Map<String, Integer> counts = countEnabledQuestions();
        for (CoCategory record : records) {
            record.setArticleCount(counts.getOrDefault(record.getId(), 0));
        }
    }

    public void refreshArticleCount(String categoryId) {
        if (StringUtils.isBlank(categoryId)) {
            return;
        }
        long n = questionMapper.selectCount(new LambdaQueryWrapper<CoQuestion>()
                .eq(CoQuestion::getStatus, 1)
                .eq(CoQuestion::getCategoryId, categoryId));
        update(new LambdaUpdateWrapper<CoCategory>()
                .eq(CoCategory::getId, categoryId)
                .set(CoCategory::getArticleCount, (int) n));
    }

    private Map<String, Integer> countEnabledQuestions() {
        List<CoQuestion> rows = questionMapper.selectList(new LambdaQueryWrapper<CoQuestion>()
                .eq(CoQuestion::getStatus, 1)
                .select(CoQuestion::getCategoryId));
        Map<String, Integer> map = new LinkedHashMap<>();
        for (CoQuestion question : rows) {
            if (StringUtils.isBlank(question.getCategoryId())) {
                continue;
            }
            map.merge(question.getCategoryId(), 1, Integer::sum);
        }
        return map;
    }

    private CategoryVo toFlatVo(CoCategory category, Map<String, Integer> counts) {
        CategoryVo vo = new CategoryVo();
        vo.setId(category.getId());
        vo.setName(category.getName());
        vo.setIcon(category.getIcon());
        vo.setOrder(category.getOrderNum());
        vo.setGroup(category.getGroupName());
        vo.setArticleCount(counts.getOrDefault(category.getId(), 0));
        vo.setChildren(List.of());
        return vo;
    }
}
