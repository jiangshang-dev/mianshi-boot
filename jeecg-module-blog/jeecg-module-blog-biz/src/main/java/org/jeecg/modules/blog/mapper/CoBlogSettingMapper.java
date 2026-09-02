package org.jeecg.modules.blog.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CoBlogSettingMapper {

    String findValue(@Param("key") String key);

    int updateValue(@Param("key") String key, @Param("value") String value);

    int insertValue(@Param("id") String id, @Param("key") String key, @Param("value") String value);
}
