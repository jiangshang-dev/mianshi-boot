package org.jeecg.modules.mianshi.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.TypeReference;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.RedisUtil;
import org.jeecg.modules.mianshi.constant.MianshiRedisKey;
import org.jeecg.modules.mianshi.entity.CoCategory;
import org.jeecg.modules.mianshi.entity.CoCategoryGroup;
import org.jeecg.modules.mianshi.mapper.CoCategoryGroupMapper;
import org.jeecg.modules.mianshi.vo.CategoryGroupAppVo;
import org.jeecg.modules.mianshi.vo.CategoryVo;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class CoCategoryGroupService extends ServiceImpl<CoCategoryGroupMapper, CoCategoryGroup> {

    public static final String DEFAULT_BG = "#F3F4F6";
    public static final String DEFAULT_TEXT = "#374151";

    private final RedisUtil redisUtil;
    private final CoCategoryService categoryService;

    public List<CoCategoryGroup> listEnabled() {
        return list(new LambdaQueryWrapper<CoCategoryGroup>()
                .eq(CoCategoryGroup::getStatus, 1)
                .orderByAsc(CoCategoryGroup::getOrderNum)
                .orderByAsc(CoCategoryGroup::getName));
    }

    public List<CategoryGroupAppVo> listAppSections() {
        List<CategoryGroupAppVo> cached = readAppSectionsCache();
        if (cached != null) {
            log.info("首页分类命中缓存 size={}", cached.size());
            return cached;
        }
        List<CategoryGroupAppVo> sections = loadAppSections();
        writeAppSectionsCache(sections);
        log.info("首页分类写入缓存 size={}", sections.size());
        return sections;
    }

    public void evictAppCategoryCache() {
        redisUtil.del(MianshiRedisKey.APP_CATEGORY_GROUPS);
        log.info("删除首页分类缓存 key={}", MianshiRedisKey.APP_CATEGORY_GROUPS);
    }

    private List<CategoryGroupAppVo> loadAppSections() {
        List<CategoryVo> categories = categoryService.listAppCategories();
        Map<String, List<CategoryVo>> byGroup = new LinkedHashMap<>();
        for (CategoryVo category : categories) {
            String group = StringUtils.defaultIfBlank(category.getGroup(), "技能");
            byGroup.computeIfAbsent(group, k -> new ArrayList<>()).add(category);
        }

        List<CoCategoryGroup> allGroups = list(new LambdaQueryWrapper<CoCategoryGroup>()
                .orderByAsc(CoCategoryGroup::getOrderNum)
                .orderByAsc(CoCategoryGroup::getName));
        Set<String> knownNames = new HashSet<>();
        for (CoCategoryGroup group : allGroups) {
            if (StringUtils.isNotBlank(group.getName())) {
                knownNames.add(group.getName());
            }
        }

        List<CategoryGroupAppVo> sections = new ArrayList<>();
        for (CoCategoryGroup group : allGroups) {
            if (group.getStatus() == null || group.getStatus() != 1) {
                continue;
            }
            List<CategoryVo> items = byGroup.remove(group.getName());
            if (items == null || items.isEmpty()) {
                continue;
            }
            sections.add(toVo(group, items));
        }
        for (Map.Entry<String, List<CategoryVo>> extra : byGroup.entrySet()) {
            if (extra.getValue().isEmpty() || knownNames.contains(extra.getKey())) {
                continue;
            }
            CoCategoryGroup fallback = new CoCategoryGroup();
            fallback.setName(extra.getKey());
            fallback.setTitle(extra.getKey());
            fallback.setBgColor(DEFAULT_BG);
            fallback.setTextColor(DEFAULT_TEXT);
            fallback.setOrderNum(999);
            sections.add(toVo(fallback, extra.getValue()));
        }
        return sections;
    }

    private List<CategoryGroupAppVo> readAppSectionsCache() {
        Object cached = redisUtil.get(MianshiRedisKey.APP_CATEGORY_GROUPS);
        if (cached == null) {
            return null;
        }
        try {
            String json = cached instanceof String ? (String) cached : JSON.toJSONString(cached);
            if (StringUtils.isBlank(json) || "null".equals(json)) {
                return null;
            }
            return JSON.parseObject(json, new TypeReference<List<CategoryGroupAppVo>>() {
            });
        } catch (Exception e) {
            log.warn("首页分类缓存解析失败，回源数据库 key={}", MianshiRedisKey.APP_CATEGORY_GROUPS, e);
            redisUtil.del(MianshiRedisKey.APP_CATEGORY_GROUPS);
        }
        return null;
    }

    private void writeAppSectionsCache(List<CategoryGroupAppVo> sections) {
        redisUtil.set(MianshiRedisKey.APP_CATEGORY_GROUPS, JSON.toJSONString(sections),
                MianshiRedisKey.APP_CATEGORY_GROUPS_TTL);
    }

    @Transactional(rollbackFor = Exception.class)
    public void renameAndCascade(String oldName, String newName) {
        if (StringUtils.isBlank(oldName) || StringUtils.equals(oldName, newName)) {
            return;
        }
        categoryService.update(new LambdaUpdateWrapper<CoCategory>()
                .eq(CoCategory::getGroupName, oldName)
                .set(CoCategory::getGroupName, newName));
    }

    public void assertDeletable(String name) {
        long used = categoryService.count(new LambdaQueryWrapper<CoCategory>()
                .eq(CoCategory::getGroupName, name));
        if (used > 0) {
            throw new JeecgBootException("该分区下还有 " + used + " 个分类，请先改分类类型或删除分类");
        }
    }

    private static CategoryGroupAppVo toVo(CoCategoryGroup group, List<CategoryVo> items) {
        CategoryGroupAppVo vo = new CategoryGroupAppVo();
        vo.setName(group.getName());
        vo.setTitle(StringUtils.defaultIfBlank(group.getTitle(), group.getName()));
        vo.setBgColor(StringUtils.defaultIfBlank(group.getBgColor(), DEFAULT_BG));
        vo.setTextColor(StringUtils.defaultIfBlank(group.getTextColor(), DEFAULT_TEXT));
        vo.setOrderNum(group.getOrderNum() == null ? 0 : group.getOrderNum());
        vo.setItems(items);
        return vo;
    }
}
