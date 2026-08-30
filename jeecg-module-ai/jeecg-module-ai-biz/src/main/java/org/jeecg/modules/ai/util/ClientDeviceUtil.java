package org.jeecg.modules.ai.util;

import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.util.IpUtils;

/**
 * 从请求头 / 请求体解析客户端 IP 和设备型号。
 */
public final class ClientDeviceUtil {

    public static final String DEVICE_HEADER = "X-Login-Device";

    private ClientDeviceUtil() {
    }

    public static String ip(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        return StringUtils.trimToEmpty(IpUtils.getIpAddr(request));
    }

    public static String device(HttpServletRequest request, String fromBody) {
        if (StringUtils.isNotBlank(fromBody)) {
            return normalize(fromBody);
        }
        if (request != null) {
            String header = request.getHeader(DEVICE_HEADER);
            if (StringUtils.isNotBlank(header)) {
                return normalize(header);
            }
        }
        return "";
    }

    public static String normalize(String raw) {
        if (StringUtils.isBlank(raw)) {
            return "";
        }
        String device = raw.trim().replaceAll("[\\r\\n\\t]", " ");
        if (device.length() > 64) {
            return device.substring(0, 64);
        }
        return device;
    }
}
