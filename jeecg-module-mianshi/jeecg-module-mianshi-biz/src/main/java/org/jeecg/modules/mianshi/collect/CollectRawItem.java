package org.jeecg.modules.mianshi.collect;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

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
