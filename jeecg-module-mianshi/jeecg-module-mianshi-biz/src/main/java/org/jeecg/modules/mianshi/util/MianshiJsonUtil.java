package org.jeecg.modules.mianshi.util;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import org.apache.commons.lang3.StringUtils;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class MianshiJsonUtil {

    private MianshiJsonUtil() {
    }

    public static List<String> parseStringList(String json) {
        if (StringUtils.isBlank(json)) {
            return Collections.emptyList();
        }
        try {
            JSONArray arr = JSON.parseArray(json);
            List<String> list = new ArrayList<>(arr.size());
            for (int i = 0; i < arr.size(); i++) {
                list.add(arr.getString(i));
            }
            return list;
        } catch (Exception e) {
            return Collections.emptyList();
        }
    }
}
