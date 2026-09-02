package org.jeecg.modules.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.blog.entity.CoBlogArticle;

@Mapper
public interface CoBlogArticleMapper extends BaseMapper<CoBlogArticle> {

    int incView(@Param("id") String id);

    int addLike(@Param("id") String id, @Param("delta") int delta);

    int addFavorite(@Param("id") String id, @Param("delta") int delta);

    int addComment(@Param("id") String id, @Param("delta") int delta);
}
