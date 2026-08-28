package org.jeecg.modules.mianshi.vo;

import lombok.Data;
import org.jeecg.modules.mianshi.entity.CoQuestionComment;

@Data
public class CommentAdminDetailVo {
    private CoQuestionComment comment;
    private CoQuestionComment thread;
}
