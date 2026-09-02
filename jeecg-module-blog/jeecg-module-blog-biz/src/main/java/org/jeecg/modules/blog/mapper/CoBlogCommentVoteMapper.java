package org.jeecg.modules.blog.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.jeecg.modules.blog.entity.CoBlogCommentVote;
import org.jeecg.modules.blog.vo.BlogCommentVoteRow;

import java.util.List;

@Mapper
public interface CoBlogCommentVoteMapper extends BaseMapper<CoBlogCommentVote> {

    List<BlogCommentVoteRow> findUserVotes(@Param("userId") Long userId, @Param("articleId") String articleId);

    int addLike(@Param("id") String id, @Param("delta") int delta);

    int addDislike(@Param("id") String id, @Param("delta") int delta);
}
