package org.jeecg.modules.video.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.jeecg.modules.video.entity.CoVideo;
import org.jeecg.modules.video.mapper.CoVideoMapper;
import org.jeecg.modules.video.service.ICoVideoService;
import org.springframework.stereotype.Service;

@Service
public class CoVideoServiceImpl extends ServiceImpl<CoVideoMapper, CoVideo> implements ICoVideoService {
}
