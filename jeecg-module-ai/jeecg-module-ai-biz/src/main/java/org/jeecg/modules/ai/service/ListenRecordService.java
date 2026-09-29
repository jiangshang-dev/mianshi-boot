package org.jeecg.modules.ai.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.util.oss.OssBootUtil;
import org.jeecg.modules.ai.entity.CoListenTurn;
import org.jeecg.modules.ai.mapper.CoListenTurnMapper;
import org.jeecg.modules.ai.vo.ListenHistorySessionVo;
import org.jeecg.modules.ai.vo.ListenHistoryTurnVo;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 辅助面试回看，以及面试官原声转 MP3 后上传 OSS。
 * 客户端只在聆听面试官时采集，候选人回答前会停麦，这里不会收到候选人的声音。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ListenRecordService {

    private static final int MAX_BYTES = 12 * 1024 * 1024;
    private static final int MIN_PCM = 8000;
    /** 16kHz * 16bit * 3 分钟 */
    private static final int MAX_PCM = 16000 * 2 * 180;
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
            .withZone(ZoneId.of("Asia/Shanghai"));
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyyMMdd")
            .withZone(ZoneId.of("Asia/Shanghai"));

    private final CoListenTurnMapper turnMapper;

    public List<ListenHistorySessionVo> sessions(String userId) {
        if (StringUtils.isBlank(userId)) {
            return List.of();
        }
        Page<CoListenTurn> page = new Page<>(1, 500, false);
        List<CoListenTurn> rows = turnMapper.selectPage(page, new LambdaQueryWrapper<CoListenTurn>()
                .eq(CoListenTurn::getUserId, userId)
                .orderByDesc(CoListenTurn::getCreateTime)).getRecords();
        Map<String, List<CoListenTurn>> groups = new LinkedHashMap<>();
        for (CoListenTurn row : rows) {
            if (row == null || StringUtils.isBlank(row.getSessionId())) {
                continue;
            }
            List<CoListenTurn> bucket = groups.get(row.getSessionId());
            if (bucket == null) {
                if (groups.size() >= 30) {
                    continue;
                }
                bucket = new ArrayList<>();
                groups.put(row.getSessionId(), bucket);
            }
            bucket.add(row);
        }
        List<ListenHistorySessionVo> list = new ArrayList<>();
        for (Map.Entry<String, List<CoListenTurn>> entry : groups.entrySet()) {
            List<CoListenTurn> bucket = entry.getValue();
            bucket.sort(Comparator.comparingInt(row -> row.getSeq() == null ? 0 : row.getSeq()));
            ListenHistorySessionVo vo = new ListenHistorySessionVo();
            vo.setSessionId(entry.getKey());
            vo.setTurnCount(bucket.size());
            vo.setTitle(titleOf(bucket));
            vo.setCreateTime(fmt(earliest(bucket)));
            list.add(vo);
        }
        return list;
    }

    public List<ListenHistoryTurnVo> turns(String userId, String sessionId) {
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(sessionId)) {
            return List.of();
        }
        List<CoListenTurn> rows = turnMapper.selectList(new LambdaQueryWrapper<CoListenTurn>()
                .eq(CoListenTurn::getUserId, userId)
                .eq(CoListenTurn::getSessionId, sessionId)
                .orderByAsc(CoListenTurn::getSeq)
                .orderByAsc(CoListenTurn::getCreateTime));
        List<ListenHistoryTurnVo> list = new ArrayList<>();
        for (CoListenTurn row : rows) {
            ListenHistoryTurnVo vo = new ListenHistoryTurnVo();
            vo.setId(row.getId());
            vo.setTurnId(row.getTurnId());
            vo.setSeq(row.getSeq());
            vo.setQuestionText(StringUtils.defaultString(row.getQuestionText()));
            vo.setAnswerText(StringUtils.defaultString(row.getAnswerText()));
            vo.setAudioUrl(StringUtils.defaultString(row.getAudioUrl()));
            vo.setAudioMs(row.getAudioMs() == null ? 0 : row.getAudioMs());
            vo.setCreateTime(fmt(row.getCreateTime()));
            list.add(vo);
        }
        return list;
    }

    public Result<String> storeAudio(String userId, String turnId, MultipartFile file) {
        if (StringUtils.isBlank(userId) || StringUtils.isBlank(turnId)) {
            return Result.error("缺少回合");
        }
        if (file == null || file.isEmpty()) {
            return Result.error("没有录音");
        }
        if (file.getSize() > MAX_BYTES) {
            return Result.error("录音太长");
        }
        CoListenTurn turn = turnMapper.selectOne(new LambdaQueryWrapper<CoListenTurn>()
                .eq(CoListenTurn::getTurnId, turnId));
        if (turn == null) {
            return Result.error("回合还没保存");
        }
        if (!userId.equals(turn.getUserId())) {
            return Result.error("不能上传别人的录音");
        }
        try {
            byte[] pcm = ListenWav.pcm16k(file.getBytes());
            if (pcm.length < MIN_PCM) {
                return Result.error("录音太短");
            }
            if (pcm.length > MAX_PCM) {
                pcm = Arrays.copyOfRange(pcm, pcm.length - MAX_PCM, pcm.length);
            }
            byte[] mp3 = ListenMp3Encoder.encode(pcm);
            String day = DAY.format(new Date().toInstant());
            String key = "listen/audio/" + day + "/" + safeName(turnId) + ".mp3";
            String url = OssBootUtil.upload(new ByteArrayInputStream(mp3), key, "audio/mpeg");
            if (StringUtils.isBlank(url)) {
                return Result.error("原声上传失败");
            }
            turn.setAudioUrl(url);
            turn.setAudioMs(pcm.length / 32);
            turn.setUpdateTime(new Date());
            turnMapper.updateById(turn);
            return Result.OK(url);
        } catch (Exception e) {
            log.warn("辅助面试原声保存失败 turnId={}", turnId, e);
            return Result.error("原声保存失败");
        }
    }

    private static String titleOf(List<CoListenTurn> bucket) {
        for (CoListenTurn row : bucket) {
            if (StringUtils.isNotBlank(row.getQuestionText())) {
                return StringUtils.abbreviate(row.getQuestionText().trim(), 42);
            }
        }
        return "AI辅助面试";
    }

    private static Date earliest(List<CoListenTurn> bucket) {
        Date earliest = null;
        for (CoListenTurn row : bucket) {
            if (row.getCreateTime() == null) {
                continue;
            }
            if (earliest == null || row.getCreateTime().before(earliest)) {
                earliest = row.getCreateTime();
            }
        }
        return earliest;
    }

    private static String fmt(Date date) {
        if (date == null) {
            return "";
        }
        return TIME.format(date.toInstant());
    }

    private static String safeName(String turnId) {
        String cleaned = turnId.replaceAll("[^0-9A-Za-z_-]", "");
        if (cleaned.length() > 64) {
            return cleaned.substring(0, 64);
        }
        return cleaned.length() > 0 ? cleaned : "turn";
    }
}
