package org.jeecg.modules.access.api;

import org.jeecg.modules.access.api.model.AccessConfig;
import org.jeecg.modules.access.api.model.AccessDecision;
import org.jeecg.modules.access.api.model.ContentRef;

/**
 * 统一内容访问权限判定。
 * 判定结果只给出“能否看受保护部分”，不返回被保护正文。
 */
public interface ContentAccessFacade {

    /** 判定当前用户对内容的访问结果 */
    AccessDecision decide(Long userId, ContentRef ref);

    /** 是否允许获取关联资源（内容权限 AND 资源权限） */
    boolean canAccessResource(Long userId, ContentRef ref, String resourceId);

    /** 内容发布/编辑时校验权限配置合法性 */
    void validatePublishConfig(Long userId, ContentRef ref, AccessConfig config);
}
