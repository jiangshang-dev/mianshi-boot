package org.jeecg.modules.resource.api;

import org.jeecg.modules.resource.api.model.PanLinkAdminView;
import org.jeecg.modules.resource.api.model.PanLinkDTO;
import org.jeecg.modules.resource.api.model.PanLinkUnlockView;
import org.jeecg.modules.resource.api.model.PanLinkView;

import java.util.List;

/**
 * 内容网盘链接能力：发布时写入，详情只返回脱敏信息，解锁后才给明文。
 */
public interface PanLinkFacade {

    /**
     * 保存内容网盘链接（全量覆盖）。
     * links 为 null 表示不修改；空列表表示清空。
     */
    void save(String contentType, String contentId, String spaceId, Long userId, List<PanLinkDTO> links);

    /** 内容详情的网盘链接列表，不含明文 */
    List<PanLinkView> list(String contentType, String contentId);

    /** 按资源ID解锁，校验平台会员/空间会员；作者本人直接放行 */
    PanLinkUnlockView unlock(Long userId, String resourceId);

    /** 管理端：内容网盘链接明文（含地址与提取码） */
    List<PanLinkAdminView> listWithSecret(String contentType, String contentId);
}
