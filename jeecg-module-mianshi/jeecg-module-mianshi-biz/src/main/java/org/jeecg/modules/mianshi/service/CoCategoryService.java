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
import java.util.Comparator;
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
        List<CoCategory> children = list(new LambdaQueryWrapper<CoCategory>()
                .eq(CoCategory::getParentId, categoryId));
        children.forEach(c -> ids.add(c.getId()));
        return ids;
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
                .orderByAsc(CoCategory::getOrderNum));

        Map<String, List<CoCategory>> childrenMap = all.stream()
                .filter(c -> StringUtils.isNotBlank(c.getParentId()))
                .collect(Collectors.groupingBy(CoCategory::getParentId));

        return all.stream()
                .filter(c -> StringUtils.isBlank(c.getParentId()))
                .sorted(Comparator.comparingInt(c -> c.getOrderNum() == null ? 0 : c.getOrderNum()))
                .map(parent -> toVo(parent, childrenMap.getOrDefault(parent.getId(), List.of())))
                .collect(Collectors.toList());
    }

    private CategoryVo toVo(CoCategory parent, List<CoCategory> children) {
        CategoryVo vo = new CategoryVo();
        vo.setId(parent.getId());
        vo.setName(parent.getName());
        vo.setIcon(parent.getIcon());
        vo.setOrder(parent.getOrderNum());
        vo.setGroup(parent.getGroupName());
        vo.setParentId(parent.getParentId());
        vo.setArticleCount(parent.getArticleCount());

        List<CategoryVo.SubCategoryVo> childVos = new ArrayList<>();
        children.stream()
                .sorted(Comparator.comparingInt(c -> c.getOrderNum() == null ? 0 : c.getOrderNum()))
                .forEach(child -> {
                    CategoryVo.SubCategoryVo sub = new CategoryVo.SubCategoryVo();
                    sub.setId(child.getId());
                    sub.setName(child.getName());
                    sub.setParentId(child.getParentId());
                    sub.setPath(StringUtils.defaultIfBlank(child.getPath(), child.getId()));
                    sub.setArticleCount(child.getArticleCount());
                    childVos.add(sub);
                });
        vo.setChildren(childVos);
        return vo;
    }
}
