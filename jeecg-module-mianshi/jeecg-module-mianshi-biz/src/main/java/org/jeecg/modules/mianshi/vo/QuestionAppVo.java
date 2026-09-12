package org.jeecg.modules.mianshi.vo;

import lombok.Data;

import java.util.List;

@Data
public class QuestionAppVo {

    private String id;
    private String title;
    private String categoryId;
    private String categoryName;
    private List<String> tags;
    private String difficulty;
    private boolean hot;
    private String answer;
    private String interviewAnswer;
    private List<String> knowledgePoints;
    private List<String> bilibiliUrls;
    private Integer viewCount;
}
