package org.jeecg.modules.book.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class BookHomeVo {
    private BookItemVo continueReading;
    private List<BookCategoryVo> categories = new ArrayList<>();
    private List<BookItemVo> weekly = new ArrayList<>();
    private List<BookItemVo> featured = new ArrayList<>();
}
