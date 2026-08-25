package org.jeecg.modules.ai.api;

/**
 * 用户模块/题库模块提供当前账号的全局简历，供模拟面试注入。
 */
@FunctionalInterface
public interface IResumeContextProvider {

    ResumeContext findCurrent(String userId);

    record ResumeContext(
            String id,
            String fileName,
            String textPreview,
            String textContent
    ) {
    }
}
