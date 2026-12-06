package org.jeecg.modules.resource.api;

import org.jeecg.modules.resource.api.model.ResourceLink;
import org.jeecg.modules.resource.api.model.ResourceView;

import java.util.List;

/**
 * 统一资源能力：详情不含明文链接，解锁后才解密返回。
 */
public interface ResourceAccessFacade {

    /** 资源详情（不含明文网盘地址与提取码） */
    ResourceView detail(Long userId, String resourceId);

    /** 鉴权通过后解密返回链接，并写访问日志 */
    ResourceLink unlock(Long userId, String resourceId);

    /** 内容绑定资源（博客/论坛/视频发布或编辑时调用） */
    void bindContent(String contentType, String contentId, List<String> resourceIds);
}
