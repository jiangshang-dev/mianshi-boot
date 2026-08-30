package org.jeecg.modules.ai.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.ai.entity.CoAiChatSession;

import java.util.List;

public interface CoAiChatSessionMapper extends BaseMapper<CoAiChatSession> {

    @Select("SELECT IFNULL(NULLIF(nickname,''), username) FROM co_user WHERE id = #{id} LIMIT 1")
    String findNickname(@Param("id") String id);

    @Select("SELECT id FROM co_user WHERE nickname LIKE CONCAT('%', #{kw}, '%') OR username LIKE CONCAT('%', #{kw}, '%')")
    List<String> findUserIdsByKeyword(@Param("kw") String kw);

    @Select("SELECT login_device FROM co_user WHERE id = #{id} LIMIT 1")
    String findLoginDevice(@Param("id") String id);
}
