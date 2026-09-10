package org.jeecg.modules.search.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * App 首页全局搜索响应：按 Tab 分组 + 全部列表
 */
@Data
public class GlobalSearchResultVo {

    /** 原始关键词 */
    private String keyword;

    /** 全部类型命中（带 type 标记，供「全部」Tab） */
    private List<SearchHitVo> all = new ArrayList<>();

    /** 题目命中 */
    private List<SearchHitVo> questions = new ArrayList<>();

    /** 图书命中 */
    private List<SearchHitVo> books = new ArrayList<>();

    /** 专栏命中 */
    private List<SearchHitVo> blogs = new ArrayList<>();

    /** 广场命中 */
    private List<SearchHitVo> forums = new ArrayList<>();
}
