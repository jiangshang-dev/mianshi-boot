package org.jeecg.modules.forum.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.forum.entity.CoForumPost;

@Mapper
public interface CoForumPostMapper extends BaseMapper<CoForumPost> {

    int incView(@Param("id") String id);

    int addLike(@Param("id") String id, @Param("delta") int delta);

    int addReply(@Param("id") String id, @Param("delta") int delta);

    int addFavorite(@Param("id") String id, @Param("delta") int delta);
}
