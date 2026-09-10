package org.jeecg.modules.search.dto;

import lombok.Data;

import java.io.Serializable;

/**
 * 全局搜索索引同步消息（业务模块 CRUD 后发往 RabbitMQ，由 search 模块消费写 ES）
 */
@Data
public class SearchSyncMessage implements Serializable {

    /** 串行化版本号 */
    private static final long serialVersionUID = 1L;

    /** RabbitMQ 队列名：全局搜索索引同步 */
    public static final String QUEUE = "co.app.search.sync";

    /** 动作：新增或更新索引文档 */
    public static final String ACTION_SAVE = "SAVE";

    /** 动作：从索引中删除文档 */
    public static final String ACTION_DELETE = "DELETE";

    /** 业务类型：面试题目 */
    public static final String TYPE_QUESTION = "question";

    /** 业务类型：技术图书 */
    public static final String TYPE_BOOK = "book";

    /** 业务类型：专栏文章 */
    public static final String TYPE_BLOG = "blog";

    /** 业务类型：广场帖子 */
    public static final String TYPE_FORUM = "forum";

    /** SAVE / DELETE */
    private String action;

    /** question / book / blog / forum */
    private String bizType;

    /** 业务主键（写入 ES 文档 id 时会拼上 bizType 前缀防冲突） */
    private String id;

    /** 展示标题 */
    private String title;

    /** 摘要 / 正文节选（搜索与列表展示） */
    private String summary;

    /** 分类名称（可选） */
    private String categoryName;

    /** 封面图（图书/专栏可选） */
    private String coverUrl;

    /** 作者或昵称（可选） */
    private String authorName;

    /** 标签原文（题目等，可选） */
    private String tags;

    /** 业务状态：1 表示可被 App 搜到，其它状态索引侧会删除 */
    private Integer status;

    /** 拼好的全文检索字段（标题+摘要+标签+分类） */
    private String searchText;
}
