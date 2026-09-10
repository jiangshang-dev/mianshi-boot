package org.jeecg.modules.mall.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mall.entity.CoMallCategory;
import org.jeecg.modules.mall.entity.CoMallProduct;
import org.jeecg.modules.mall.mapper.CoMallCategoryMapper;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class CoMallCategoryService extends ServiceImpl<CoMallCategoryMapper, CoMallCategory> {

    public List<CoMallCategory> listOnSale() {
        return lambdaQuery()
                .eq(CoMallCategory::getStatus, 1)
                .orderByAsc(CoMallCategory::getSortNo)
                .list();
    }

    public void fillNames(Collection<CoMallProduct> products) {
        if (products == null || products.isEmpty()) {
            return;
        }
        Set<String> ids = new HashSet<>();
        for (CoMallProduct product : products) {
            if (product != null && StringUtils.isNotBlank(product.getCategoryId())) {
                ids.add(product.getCategoryId());
            }
        }
        if (ids.isEmpty()) {
            return;
        }
        Map<String, String> names = new HashMap<>();
        for (CoMallCategory category : listByIds(ids)) {
            names.put(category.getId(), category.getName());
        }
        for (CoMallProduct product : products) {
            if (product != null && StringUtils.isNotBlank(product.getCategoryId())) {
                product.setCategoryName(names.get(product.getCategoryId()));
            }
        }
    }
}
