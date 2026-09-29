package org.jeecg.modules.ai.service;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

/** 从客户端上传的 WAV 里取出 16kHz 单声道 16bit PCM。没有 WAV 头时按裸 PCM 处理。 */
public final class ListenWav {

    private ListenWav() {
    }

    public static byte[] pcm16k(byte[] raw) throws IOException {
        if (raw == null || raw.length < 2) {
            throw new IOException("没有录音");
        }
        if (raw.length >= 12 && raw[0] == 'R' && raw[1] == 'I' && raw[2] == 'F' && raw[3] == 'F') {
            return fromWav(raw);
        }
        int even = raw.length - (raw.length % 2);
        return Arrays.copyOf(raw, even);
    }

    private static byte[] fromWav(byte[] raw) throws IOException {
        int pos = 12;
        int rate = 0;
        int channels = 0;
        int bits = 0;
        byte[] data = null;
        while (pos + 8 <= raw.length) {
            String id = new String(raw, pos, 4, StandardCharsets.US_ASCII);
            int size = ByteBuffer.wrap(raw, pos + 4, 4).order(ByteOrder.LITTLE_ENDIAN).getInt();
            int start = pos + 8;
            if (size < 0 || start > raw.length) {
                break;
            }
            int end = Math.min(raw.length, start + size);
            if ("fmt ".equals(id) && end - start >= 16) {
                ByteBuffer fmt = ByteBuffer.wrap(raw, start, 16).order(ByteOrder.LITTLE_ENDIAN);
                int audioFormat = fmt.getShort() & 0xffff;
                channels = fmt.getShort() & 0xffff;
                rate = fmt.getInt();
                if (audioFormat != 1) {
                    throw new IOException("只接受 PCM 录音");
                }
                fmt.getInt();
                fmt.getShort();
                bits = fmt.getShort() & 0xffff;
            } else if ("data".equals(id)) {
                data = Arrays.copyOfRange(raw, start, end);
            }
            int step = size + (size % 2);
            if (step < 0) {
                break;
            }
            pos = start + step;
        }
        if (rate != 16000 || channels != 1 || bits != 16) {
            throw new IOException("录音格式不对");
        }
        if (data == null || data.length < 2) {
            throw new IOException("没有音频数据");
        }
        int even = data.length - (data.length % 2);
        if (even != data.length) {
            return Arrays.copyOf(data, even);
        }
        return data;
    }
}
