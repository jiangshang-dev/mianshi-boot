package org.jeecg.modules.user.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.user.entity.CoAppCheckin;

@Mapper
public interface CoAppCheckinMapper extends BaseMapper<CoAppCheckin> {

    CoAppCheckin selectLatestByUserId(@Param("userId") String userId);
}
