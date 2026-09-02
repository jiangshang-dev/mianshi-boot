package org.jeecg.modules.blog.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CoBlogUserGuardMapper {

    Integer findCommentEnabled(@Param("id") Long id);

    Integer findViolateCount(@Param("id") Long id);

    int incrementViolate(@Param("id") Long id, @Param("updateTime") long updateTime);

    int disableIfReached(@Param("id") Long id, @Param("maxViolate") int maxViolate, @Param("updateTime") long updateTime);
}
