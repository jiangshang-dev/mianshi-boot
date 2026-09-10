package org.jeecg.modules.book.vo;

import lombok.Data;

@Data
public class BookCategoryVo {
    private String id;
    private String name;
    private String icon;
    private String intro;
    private Integer bookCount;
}
