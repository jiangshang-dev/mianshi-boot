package org.jeecg.modules.forum.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CoForumSettingMapper {

    String findValue(@Param("key") String key);

    int updateValue(@Param("key") String key, @Param("value") String value);

    int insertValue(@Param("id") String id, @Param("key") String key, @Param("value") String value);
}
