package org.jeecg.modules.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.blog.entity.CoBlogRead;

import java.util.Date;

@Mapper
public interface CoBlogReadMapper extends BaseMapper<CoBlogRead> {

    int countRewardedSince(@Param("userId") Long userId, @Param("start") Date start);
}
