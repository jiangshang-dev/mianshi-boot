package org.jeecg.modules.ai.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CoAiUserGuardMapper {

    @Select("SELECT IFNULL(ai_enabled, 1) FROM co_user WHERE id = #{id} LIMIT 1")
    Integer findAiEnabled(@Param("id") String id);

    @Select("SELECT IFNULL(ai_violate_count, 0) FROM co_user WHERE id = #{id} LIMIT 1")
    Integer findViolateCount(@Param("id") String id);

    @Update("UPDATE co_user SET ai_violate_count = IFNULL(ai_violate_count, 0) + 1, update_time = #{updateTime} WHERE id = #{id}")
    int incrementViolate(@Param("id") String id, @Param("updateTime") long updateTime);

    @Update("UPDATE co_user SET ai_enabled = 0, update_time = #{updateTime} WHERE id = #{id} AND IFNULL(ai_violate_count, 0) >= #{maxViolate}")
    int disableIfReached(@Param("id") String id,
                         @Param("maxViolate") int maxViolate,
                         @Param("updateTime") long updateTime);
}
