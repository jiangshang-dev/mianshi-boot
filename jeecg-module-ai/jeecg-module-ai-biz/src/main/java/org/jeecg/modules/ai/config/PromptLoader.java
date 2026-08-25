package org.jeecg.modules.ai.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;
import org.springframework.util.StreamUtils;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 提示词加载：classpath:prompts/*.txt，带缓存。对齐 ruankao-back PromptLoader。
 */
@Slf4j
@Component
public class PromptLoader {

    private final ResourceLoader resourceLoader;
    private final Map<String, String> cache = new ConcurrentHashMap<>();

    public PromptLoader(ResourceLoader resourceLoader) {
        this.resourceLoader = resourceLoader;
    }

    public String load(String location) {
        return cache.computeIfAbsent(location, this::read);
    }

    private String read(String location) {
        try {
            Resource resource = resourceLoader.getResource(location);
            if (!resource.exists()) {
                throw new IllegalStateException("提示词文件不存在: " + location);
            }
            try (InputStream in = resource.getInputStream()) {
                return StreamUtils.copyToString(in, StandardCharsets.UTF_8).trim();
            }
        } catch (Exception e) {
            throw new IllegalStateException("读取提示词失败: " + location, e);
        }
    }
}
