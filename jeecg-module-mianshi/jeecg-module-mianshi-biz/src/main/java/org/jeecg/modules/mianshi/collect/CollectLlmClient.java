package org.jeecg.modules.mianshi.collect;

import cn.hutool.core.util.StrUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import io.agentscope.core.agent.RuntimeContext;
import io.agentscope.core.message.Base64Source;
import io.agentscope.core.message.ImageBlock;
import io.agentscope.core.message.Msg;
import io.agentscope.core.message.MsgRole;
import io.agentscope.core.message.TextBlock;
import io.agentscope.core.model.GenerateOptions;
import io.agentscope.core.model.OpenAIChatModel;
import io.agentscope.core.state.AgentStateStore;
import io.agentscope.core.tool.Toolkit;
import io.agentscope.harness.agent.HarnessAgent;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.config.CoCollectProperties;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.*;

/**
 * 采集漏斗调模型：文本出题和扫描件识图都走 AgentScope 2 HarnessAgent.call()。
 * <p>
 * 约定只认一段 JSON：{"questions":[...]}。思考过程、Markdown 围栏、被 maxTokens 截断的尾巴
 * 都会让 {@link #parseJsonObject} 失败；失败时返回空对象，调用方看到的就是「产出 0」。
 */
@Slf4j
@Component
public class CollectLlmClient {

    private final CoCollectProperties properties;
    private final AgentStateStore stateStore;
    private final Path harnessWorkspace;

    public CollectLlmClient(CoCollectProperties properties, ObjectProvider<AgentStateStore> stateStoreProvider) {
        this.properties = properties;
        this.stateStore = stateStoreProvider.getIfAvailable();
        this.harnessWorkspace = Path.of(System.getProperty("java.io.tmpdir"), "mianshi-collect-harness");
        try {
            Files.createDirectories(this.harnessWorkspace);
        } catch (IOException e) {
            log.info("无法创建采集 HarnessAgent 工作目录: {}, e: {}", this.harnessWorkspace, e.getMessage());
            throw new IllegalStateException("无法创建采集 HarnessAgent 工作目录: " + this.harnessWorkspace, e);
        }
    }

    public boolean configured() {
        return StringUtils.isNotBlank(properties.getLlmApiKey()) && !"EMPTY".equalsIgnoreCase(properties.getLlmApiKey());
    }

    public String chat(String model, String system, String user, int maxTokens) {
        if (!configured()) {
            return "";
        }
        String useModel = StringUtils.defaultIfBlank(model, properties.getStrongModel());
        Msg userMsg = Msg.builder().role(MsgRole.USER)
                .textContent(user)
                .build();
        return callAgent(useModel, system, userMsg, maxTokens);
    }

    /**
     * 扫描件/截图：HarnessAgent + ImageBlock，和文本出题同一条链路。
     */
    public JSONObject chatVisionJson(String system, String user, byte[] image, String mime, int maxTokens) {
        if (!configured() || image == null || image.length == 0) {
            return new JSONObject();
        }
        String useModel = StringUtils.defaultIfBlank(properties.getStrongModel(), "qwen3.8-max");
        Msg userMsg = Msg.builder()
                .role(MsgRole.USER)
                .content(List.of(
                        TextBlock.builder().text(user).build(),
                        ImageBlock.builder()
                                .source(Base64Source.builder()
                                        .mediaType(StringUtils.defaultIfBlank(mime, "image/jpeg"))
                                        .data(Base64.getEncoder().encodeToString(image))
                                        .build())
                                .build()))
                .build();
        return parseJsonObject(callAgent(useModel, system, userMsg, maxTokens));
    }

    private String callAgent(String modelName, String system, Msg userMsg, int maxTokens) {
        try {
            HarnessAgent agent = this.buildAgent(modelName, system, maxTokens);
            RuntimeContext ctx = RuntimeContext.builder()
                    .sessionId("collect-" + UUID.randomUUID())
                    .userId("collector")
                    .build();
            String textContent = Objects.requireNonNull(agent.call(userMsg, ctx).block()).getTextContent();
            if (StrUtil.isBlankIfStr(textContent)) {
                log.warn("采集 LLM 空响应 model={}", modelName);
                return "";
            }
            String text = StringUtils.defaultString(textContent).trim();
            log.info("采集 LLM model={} 返回 {} 字：{}", modelName, text.length(), StringUtils.abbreviate(text, 180));
            return text;
        } catch (Exception e) {
            log.warn("采集 LLM 失败 model={}: {}", modelName, e.getMessage(), e);
            return "";
        }
    }

    private HarnessAgent buildAgent(String modelName, String sysPrompt, int maxTokens) {
        Map<String, Object> chatTemplateKwargs = Map.of("chat_template_kwargs", Map.of("enable_thinking", false));
        OpenAIChatModel model = OpenAIChatModel.builder()
                .apiKey(properties.getLlmApiKey())
                .baseUrl(properties.getLlmBaseUrl())
                .modelName(modelName)
                .stream(false)
                .generateOptions(GenerateOptions.builder()
                        .temperature(0.2)
                        .maxTokens(maxTokens)
                        .additionalBodyParams(chatTemplateKwargs)
                        .build())
                .build();

        var builder = HarnessAgent.builder()
                .name("mianshi-collect")
                .sysPrompt(sysPrompt)
                .model(model)
                .workspace(harnessWorkspace)
                .maxIters(1)
                .generateOptions(GenerateOptions.builder().build())
                .toolkit(new Toolkit())
                .disableFilesystemTools()
                .disableShellTool()
                .disableWorkspaceContext()
                .disableMemoryTools()
                .disableMemoryHooks()
                .disableSubagents()
                .disableDynamicSubagents()
                .disableToolsConfig()
                .disableDynamicSkills()
                .disableDefaultWorkspaceSkills()
                .disableCompaction()
                .disableToolResultEviction()
                .disableAtPathExpansion()
                .skillsEnabled(false);
        if (stateStore != null) {
            builder.stateStore(stateStore);
        }
        return builder.build();
    }

    /**
     * 从模型原文里抠第一个完整 JSON 对象。
     * 截断、非 JSON、围栏不完整时返回 {}，并打 warn，方便对照「产出 0」。
     */
    public static JSONObject parseJsonObject(String text) {
        String raw = StringUtils.defaultString(text).trim();
        if (raw.startsWith("```")) {
            int start = raw.indexOf('{');
            int fence = raw.lastIndexOf("```");
            if (start >= 0) {
                raw = raw.substring(start, fence > start ? fence : raw.length());
            }
        }
        int from = raw.indexOf('{');
        int to = raw.lastIndexOf('}');
        if (from < 0 || to <= from) {
            log.warn("采集 JSON 找不到对象：{}", StringUtils.abbreviate(raw, 160));
            return new JSONObject();
        }
        try {
            return JSON.parseObject(raw.substring(from, to + 1));
        } catch (Exception e) {
            log.warn("采集 JSON 解析失败：{} | 原文：{}", e.getMessage(), StringUtils.abbreviate(raw, 200));
            return new JSONObject();
        }
    }

    public static List<JSONObject> jsonArray(JSONObject obj, String key) {
        JSONArray arr = obj == null ? null : obj.getJSONArray(key);
        List<JSONObject> out = new ArrayList<>();
        if (arr == null) {
            return out;
        }
        for (int i = 0; i < arr.size(); i++) {
            JSONObject row = arr.getJSONObject(i);
            if (row != null) {
                out.add(row);
            }
        }
        return out;
    }

}
