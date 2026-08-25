package org.jeecg.modules.mianshi.entity;

/**
 * 管理端列表需要把 userId 翻译成 co_user.username。
 */
public interface CoHasUsername {
    String getUserId();

    String getUsername();

    void setUsername(String username);
}
