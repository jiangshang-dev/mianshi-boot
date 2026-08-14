package org.jeecg.modules.docs.api;

/**
 * 解析 C 端登录用户 ID（fd_user.id 转字符串）。
 */
@FunctionalInterface
public interface IDocsUserResolver {

    /**
     * @param authorization Authorization: Bearer xxx
     * @return 用户ID
     */
    String resolveUserId(String authorization);
}
