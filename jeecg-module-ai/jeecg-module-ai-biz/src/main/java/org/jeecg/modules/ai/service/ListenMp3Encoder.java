package org.jeecg.modules.ai.service;

import de.sciss.jump3r.lowlevel.LameEncoder;

import javax.sound.sampled.AudioFormat;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

/**
 * 16kHz / 16bit / 单声道小端 PCM 转 MP3。不依赖本机安装 ffmpeg。
 */
public final class ListenMp3Encoder {

    private ListenMp3Encoder() {
    }

    public static byte[] encode(byte[] pcm) throws IOException {
        if (pcm == null || pcm.length < 2) {
            throw new IOException("录音太短");
        }
        int even = pcm.length - (pcm.length % 2);
        AudioFormat format = new AudioFormat(16000f, 16, 1, true, false);
        LameEncoder encoder = new LameEncoder(format);
        try {
            ByteArrayOutputStream out = new ByteArrayOutputStream(even / 8 + 1024);
            byte[] mp3 = new byte[Math.max(encoder.getMP3BufferSize(), 4096)];
            int pcmSize = encoder.getPCMBufferSize();
            if (pcmSize % 2 != 0) {
                pcmSize -= 1;
            }
            if (pcmSize <= 0) {
                pcmSize = 2304;
            }
            int offset = 0;
            while (offset < even) {
                int len = Math.min(pcmSize, even - offset);
                if (len % 2 != 0) {
                    len -= 1;
                }
                if (len <= 0) {
                    break;
                }
                int written = encoder.encodeBuffer(pcm, offset, len, mp3);
                if (written > 0) {
                    out.write(mp3, 0, written);
                }
                offset += len;
            }
            int rest = encoder.encodeFinish(mp3);
            if (rest > 0) {
                out.write(mp3, 0, rest);
            }
            byte[] encoded = out.toByteArray();
            if (encoded.length < 16) {
                throw new IOException("mp3 编码失败");
            }
            return encoded;
        } finally {
            encoder.close();
        }
    }
}
