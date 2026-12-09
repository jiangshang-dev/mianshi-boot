package org.jeecg.modules.mianshi.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface CoSiteThemeSettingMapper {

    String findValue(@Param("key") String key);

    int updateValue(@Param("key") String key, @Param("value") String value);

    int insertValue(@Param("id") String id, @Param("key") String key, @Param("value") String value);
}
