package org.jeecg.modules.mianshi.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.ai.api.IQuestionContextProvider;
import org.jeecg.modules.mianshi.entity.CoQuestion;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class QuestionContextProvider implements IQuestionContextProvider {

    private final CoQuestionService questionService;

    @Override
    public QuestionContext find(String questionId) {
        if (StringUtils.isBlank(questionId)) {
            return null;
        }
        CoQuestion q = questionService.getByIdOrNull(questionId);
        if (q == null) {
            return null;
        }
        return new QuestionContext(q.getId(), q.getTitle(), q.getCategoryName(), q.getContent(), q.getInterviewAnswer());
    }
}
