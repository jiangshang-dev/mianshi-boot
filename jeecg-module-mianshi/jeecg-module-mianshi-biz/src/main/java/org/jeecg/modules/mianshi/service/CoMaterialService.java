package org.jeecg.modules.mianshi.service;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.collect.MaterialParser;
import org.jeecg.modules.mianshi.entity.CoMaterial;
import org.jeecg.modules.mianshi.mapper.CoMaterialMapper;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.springframework.stereotype.Service;

import java.util.Date;

@Service
public class CoMaterialService extends ServiceImpl<CoMaterialMapper, CoMaterial> {

    public void saveMaterial(CoMaterial entity, String username) {
        Date now = new Date();
        if (StringUtils.isBlank(entity.getId())) {
            entity.setId(MianshiIds.snowflake());
            entity.setCreateBy(username);
            entity.setCreateTime(now);
        }
        entity.setUpdateBy(username);
        entity.setUpdateTime(now);
        String url = StringUtils.trimToEmpty(entity.getFileUrl());
        url = firstUploadPath(url);
        entity.setFileUrl(url);
        if (StringUtils.isBlank(entity.getFileName())) {
            entity.setFileName(MaterialParser.fileNameOf(url));
        }
        if (StringUtils.isBlank(entity.getFileType())) {
            entity.setFileType(MaterialParser.fileTypeOf(entity.getFileName(), url));
        }
        if (StringUtils.isBlank(entity.getName())) {
            entity.setName(StringUtils.defaultIfBlank(entity.getFileName(), "未命名素材"));
        }
        saveOrUpdate(entity);
    }

    private String firstUploadPath(String raw) {
        String url = StringUtils.trimToEmpty(raw);
        if (url.startsWith("[")) {
            try {
                JSONArray arr = JSON.parseArray(url);
                if (arr != null && !arr.isEmpty()) {
                    Object first = arr.get(0);
                    if (first instanceof com.alibaba.fastjson.JSONObject obj) {
                        url = StringUtils.defaultIfBlank(obj.getString("filePath"), obj.getString("url"));
                    } else if (first != null) {
                        url = first.toString();
                    }
                }
            } catch (Exception ignored) {
                // keep original
            }
        }
        if (url.contains(",")) {
            url = url.split("[,，]")[0].trim();
        }
        return url;
    }
}
