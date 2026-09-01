package org.jeecg.modules.user.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.user.vo.MemberBonusVO;

import java.util.List;

@Mapper
public interface PointsAppMapper {

    List<MemberBonusVO> listActiveMemberBonuses();

    Integer selectTodayStudyMinutes(@Param("userId") String userId);
}
