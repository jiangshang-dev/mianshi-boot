package org.jeecg.modules.mianshi.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;
import org.jeecg.modules.mianshi.entity.CoQuestionCommentVote;
import org.jeecg.modules.mianshi.vo.CommentVoteRow;

import java.util.List;

@Mapper
public interface CoQuestionCommentVoteMapper extends BaseMapper<CoQuestionCommentVote> {

    @Select("SELECT comment_id AS commentId, vote AS vote FROM co_question_comment_vote "
            + "WHERE user_id = #{userId} AND comment_id IN ("
            + "SELECT id FROM co_question_comment WHERE question_id = #{questionId})")
    List<CommentVoteRow> findUserVotes(@Param("userId") String userId,
                                       @Param("questionId") String questionId);

    @Select("SELECT * FROM co_question_comment_vote WHERE user_id = #{userId} AND comment_id = #{commentId} LIMIT 1")
    CoQuestionCommentVote findOne(@Param("userId") String userId, @Param("commentId") String commentId);

    @Update("UPDATE co_question_comment SET like_count = GREATEST(IFNULL(like_count, 0) + #{delta}, 0) WHERE id = #{id}")
    int addLike(@Param("id") String id, @Param("delta") int delta);

    @Update("UPDATE co_question_comment SET dislike_count = GREATEST(IFNULL(dislike_count, 0) + #{delta}, 0) WHERE id = #{id}")
    int addDislike(@Param("id") String id, @Param("delta") int delta);
}
