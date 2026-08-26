package org.jeecg.modules.mianshi.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class CategoryGroupAppVo {

    private String name;
    private String title;
    private String bgColor;
    private String textColor;
    private Integer orderNum;
    private List<CategoryVo> items = new ArrayList<>();
}
