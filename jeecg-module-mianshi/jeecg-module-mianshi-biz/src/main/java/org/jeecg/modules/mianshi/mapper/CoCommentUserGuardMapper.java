package org.jeecg.modules.mianshi.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface CoCommentUserGuardMapper {

    @Select("SELECT IFNULL(comment_enabled, 1) FROM co_user WHERE id = #{id} LIMIT 1")
    Integer findCommentEnabled(@Param("id") String id);

    @Select("SELECT IFNULL(comment_violate_count, 0) FROM co_user WHERE id = #{id} LIMIT 1")
    Integer findViolateCount(@Param("id") String id);

    @Update("UPDATE co_user SET comment_violate_count = IFNULL(comment_violate_count, 0) + 1, update_time = #{updateTime} WHERE id = #{id}")
    int incrementViolate(@Param("id") String id, @Param("updateTime") long updateTime);

    @Update("UPDATE co_user SET comment_enabled = 0, update_time = #{updateTime} WHERE id = #{id} AND IFNULL(comment_violate_count, 0) >= #{maxViolate}")
    int disableIfReached(@Param("id") String id,
                         @Param("maxViolate") int maxViolate,
                         @Param("updateTime") long updateTime);
}
