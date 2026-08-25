package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.entity.CoCategory;
import org.jeecg.modules.mianshi.mapper.CoCategoryMapper;
import org.jeecg.modules.mianshi.vo.CategoryVo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CoCategoryService extends ServiceImpl<CoCategoryMapper, CoCategory> {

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
