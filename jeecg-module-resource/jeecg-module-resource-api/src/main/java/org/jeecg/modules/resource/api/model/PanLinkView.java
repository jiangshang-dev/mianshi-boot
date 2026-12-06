package org.jeecg.modules.resource.api.model;

import lombok.Data;

import java.io.Serializable;

/**
 * 网盘链接展示对象（不含明文地址与提取码）。
 */
@Data
public class PanLinkView implements Serializable {
    private String resourceId;
    private String panType;
    private String accessType;
}
