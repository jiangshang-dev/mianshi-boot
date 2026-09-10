package org.jeecg.modules.search.vo;

import lombok.Data;

/**
 * 单条搜索命中（App 列表项）
 */
@Data
public class SearchHitVo {

    /** 业务主键 */
    private String id;

    /** question / book / blog / forum */
    private String type;

    /** 中文类型标签：题目 / 图书 / 专栏 / 广场 */
    private String typeLabel;

    /** 标题 */
    private String title;

    /** 摘要 */
    private String summary;

    /** 分类名 */
    private String categoryName;

    /** 封面 */
    private String coverUrl;

    /** 作者 */
    private String authorName;
}
