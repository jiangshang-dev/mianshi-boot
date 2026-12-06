package org.jeecg.modules.resource.vo;

import lombok.Data;
import org.jeecg.modules.resource.entity.CoNavSite;

import java.io.Serializable;
import java.util.List;

/**
 * 导航分类及其站点。
 */
@Data
public class NavGroupVo implements Serializable {
    private String id;
    private String name;
    private String icon;
    private List<CoNavSite> sites;
}
