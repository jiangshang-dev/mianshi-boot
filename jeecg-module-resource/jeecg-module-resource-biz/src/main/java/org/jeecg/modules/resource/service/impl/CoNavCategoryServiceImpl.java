package org.jeecg.modules.resource.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.resource.entity.CoNavCategory;
import org.jeecg.modules.resource.mapper.CoNavCategoryMapper;
import org.jeecg.modules.resource.service.ICoNavCategoryService;
import org.springframework.stereotype.Service;

@Service
public class CoNavCategoryServiceImpl extends ServiceImpl<CoNavCategoryMapper, CoNavCategory> implements ICoNavCategoryService {
}
