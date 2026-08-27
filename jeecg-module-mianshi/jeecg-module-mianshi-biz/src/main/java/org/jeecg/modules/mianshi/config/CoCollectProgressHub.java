package org.jeecg.modules.mianshi.config;

import com.alibaba.fastjson.JSONObject;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.modules.mianshi.entity.CoCollectTask;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * 采集任务进度：后台线程推给管理端 EventSource，不再靠前端轮询刷表。
 */
@Slf4j
@Component
public class CoCollectProgressHub {

    private final ConcurrentHashMap<String, CopyOnWriteArrayList<SseEmitter>> emitters = new ConcurrentHashMap<>();

    public SseEmitter subscribe(String taskId, CoCollectTask snapshot) {
        SseEmitter emitter = new SseEmitter(0L);
        emitters.computeIfAbsent(taskId, key -> new CopyOnWriteArrayList<>()).add(emitter);
        emitter.onCompletion(() -> remove(taskId, emitter));
        emitter.onTimeout(() -> remove(taskId, emitter));
        emitter.onError(e -> remove(taskId, emitter));
        if (snapshot != null) {
            boolean done = finished(snapshot);
            send(emitter, snapshot, done);
            if (done) {
                completeQuietly(emitter);
            }
        }
        return emitter;
    }

    public void push(CoCollectTask task) {
        if (task == null || task.getId() == null) {
            return;
        }
        List<SseEmitter> list = emitters.get(task.getId());
        if (list == null || list.isEmpty()) {
            return;
        }
        boolean done = finished(task);
        for (SseEmitter emitter : list) {
            send(emitter, task, done);
            if (done) {
                completeQuietly(emitter);
            }
        }
        if (done) {
            emitters.remove(task.getId());
        }
    }

    private static boolean finished(CoCollectTask task) {
        return !CoCollectTask.RUNNING.equals(task.getStatus()) || Boolean.FALSE.equals(task.getAlive());
    }

    private void send(SseEmitter emitter, CoCollectTask task, boolean done) {
        JSONObject data = new JSONObject();
        data.put("id", task.getId());
        data.put("status", task.getStatus());
        data.put("rawCount", task.getRawCount());
        data.put("insertedCount", task.getInsertedCount());
        data.put("skippedCount", task.getSkippedCount());
        data.put("limitNum", task.getLimitNum());
        data.put("message", task.getMessage());
        data.put("alive", task.getAlive());
        synchronized (emitter) {
            try {
                emitter.send(SseEmitter.event().name("progress").data(data.toJSONString(), MediaType.TEXT_PLAIN));
                if (done) {
                    emitter.send(SseEmitter.event().name("done").data(data.toJSONString(), MediaType.TEXT_PLAIN));
                }
            } catch (Exception e) {
                log.debug("采集进度推送失败 task={}: {}", task.getId(), e.getMessage());
                completeQuietly(emitter);
            }
        }
    }

    private void remove(String taskId, SseEmitter emitter) {
        List<SseEmitter> list = emitters.get(taskId);
        if (list != null) {
            list.remove(emitter);
            if (list.isEmpty()) {
                emitters.remove(taskId);
            }
        }
    }

    private void completeQuietly(SseEmitter emitter) {
        emitter.complete();
    }
}
