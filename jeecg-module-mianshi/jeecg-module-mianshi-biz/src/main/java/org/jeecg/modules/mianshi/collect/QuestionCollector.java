package org.jeecg.modules.mianshi.collect;

import java.util.List;

public interface QuestionCollector {

    String name();

    List<CollectRawItem> collect(CollectContext ctx);
}
