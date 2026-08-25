package org.jeecg.modules.mianshi.vo;

import lombok.Data;

import java.util.List;

@Data
public class CategoryVo {

    private String id;
    private String name;
    private String icon;
    private Integer order;
    private String group;
    private String parentId;
    private Integer articleCount;
    private List<SubCategoryVo> children;

    @Data
    public static class SubCategoryVo {
        private String id;
        private String name;
        private String parentId;
        private String path;
        private Integer articleCount;
    }
}
