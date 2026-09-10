package org.jeecg.modules.user.enums;

/**
 * App 登录端：同一套后端，区分鸿蒙 / iOS（以及以后的 Android）。
 */
public final class ClientSource {

    public static final String HARMONY = "harmony";
    public static final String IOS = "ios";
    public static final String ANDROID = "android";
    public static final String PC = "pc";

    private ClientSource() {
    }

    public static String normalize(String raw) {
        if (raw == null) {
            return "";
        }
        String v = raw.trim().toLowerCase();
        if (v.isEmpty()) {
            return "";
        }
        if ("harmony".equals(v) || "harmonyos".equals(v) || "hongmeng".equals(v)
                || "hmos".equals(v) || "ohos".equals(v)) {
            return HARMONY;
        }
        if ("ios".equals(v) || "iphone".equals(v) || "ipad".equals(v) || "apple".equals(v)) {
            return IOS;
        }
        if ("android".equals(v)) {
            return ANDROID;
        }
        if ("pc".equals(v) || "web".equals(v) || "website".equals(v)) {
            return PC;
        }
        return "";
    }
}
