package org.jeecg.modules.mianshi.collect;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/** 本地从 Markdown / 编号问答拆出的一道原题，入库前会转成与 LLM 相同的 JSON。 */
@Data
public class CollectRawItem {

    private String source;
    private String sourceKey;
    private String title;
    private String content;
    private String sourceUrl;
    private String difficulty;
    private boolean hot;
    private List<String> tags = new ArrayList<>();
    private List<String> knowledgePoints = new ArrayList<>();
}
