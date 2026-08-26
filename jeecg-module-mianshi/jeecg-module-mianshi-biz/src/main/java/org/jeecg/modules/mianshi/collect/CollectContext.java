package org.jeecg.modules.mianshi.collect;

import lombok.Builder;
import lombok.Getter;
import org.jeecg.modules.mianshi.config.CoCollectProperties;
import org.jeecg.modules.mianshi.entity.CoCategory;

import java.util.ArrayList;
import java.util.List;

@Getter
@Builder
public class CollectContext {

    private final CoCategory category;
    private final String keyword;
    private final int limit;
    private final CollectHttp http;
    private final CoCollectProperties properties;
    @Builder.Default
    private final List<String> notes = new ArrayList<>();

    public void note(String text) {
        if (text != null && !text.isBlank()) {
            notes.add(text);
        }
    }
}
