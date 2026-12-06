package org.jeecg.modules.resource.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import org.jeecg.modules.resource.entity.CoNavCategory;
import org.jeecg.modules.resource.entity.CoNavSite;
import org.jeecg.modules.resource.mapper.CoNavCategoryMapper;
import org.jeecg.modules.resource.mapper.CoNavSiteMapper;
import org.jeecg.modules.resource.vo.NavGroupVo;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 首页导航网站。
 */
@Service
@RequiredArgsConstructor
public class NavAppService {

    private final CoNavCategoryMapper categoryMapper;
    private final CoNavSiteMapper siteMapper;

    public List<NavGroupVo> groups() {
        List<CoNavCategory> categories = categoryMapper.selectList(new LambdaQueryWrapper<CoNavCategory>()
                .eq(CoNavCategory::getStatus, 1)
                .orderByAsc(CoNavCategory::getSortNo));
        List<CoNavSite> sites = siteMapper.selectList(new LambdaQueryWrapper<CoNavSite>()
                .eq(CoNavSite::getStatus, 1)
                .orderByAsc(CoNavSite::getSortNo));
        Map<String, List<CoNavSite>> byCategory = new HashMap<>();
        for (CoNavSite site : sites) {
            byCategory.computeIfAbsent(site.getCategoryId(), k -> new ArrayList<>()).add(site);
        }
        List<NavGroupVo> out = new ArrayList<>();
        for (CoNavCategory category : categories) {
            List<CoNavSite> groupSites = byCategory.get(category.getId());
            if (groupSites == null || groupSites.isEmpty()) {
                continue;
            }
            NavGroupVo vo = new NavGroupVo();
            vo.setId(category.getId());
            vo.setName(category.getName());
            vo.setIcon(category.getIcon());
            vo.setSites(groupSites);
            out.add(vo);
        }
        return out;
    }
}
