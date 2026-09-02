package org.jeecg.modules.forum.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.forum.entity.CoForumReply;

@Mapper
public interface CoForumReplyMapper extends BaseMapper<CoForumReply> {

    int addLike(@Param("id") String id, @Param("delta") int delta);
}
