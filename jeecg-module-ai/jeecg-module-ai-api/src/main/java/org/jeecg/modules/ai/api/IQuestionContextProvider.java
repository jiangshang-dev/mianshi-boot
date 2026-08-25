package org.jeecg.modules.ai.api;

/**
 * 题库模块提供题目上下文，供 AI 对话注入 Prompt。
 */
@FunctionalInterface
public interface IQuestionContextProvider {

    QuestionContext find(String questionId);

    record QuestionContext(
            String id,
            String title,
            String categoryName,
            String content,
            String interviewAnswer
    ) {
    }
}
