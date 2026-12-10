package org.jeecg.modules.resource.api.model;

import lombok.Data;

/**
 * 管理端网盘链接明文视图。
 */
@Data
public class PanLinkAdminView {

    private String resourceId;
    private String panType;
    private String accessType;
    private String url;
    private String code;
}
