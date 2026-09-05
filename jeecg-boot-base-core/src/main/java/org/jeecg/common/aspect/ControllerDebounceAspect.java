package org.jeecg.common.aspect;

import cn.hutool.core.util.StrUtil;
import cn.hutool.crypto.digest.DigestUtil;
import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpServletRequest;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.jeecg.common.aspect.annotation.Debounce;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.system.util.JwtUtil;
import org.jeecg.common.system.vo.LoginUser;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Component;

import java.util.StringJoiner;

@Lazy
@Aspect
@Component
public class ControllerDebounceAspect {
    @Resource
    private DebounceCache debounceCache;

    private final HttpServletRequest request;

    public ControllerDebounceAspect(HttpServletRequest request) {
        this.request = request;
    }

    @Before(value = "@annotation(anno)")
    public void before(Debounce anno) {
        long now = System.currentTimeMillis();

        //根据用户、URI、参数生成key
        String submitKey = genSubmitKey();

        //存在且未过期 → 重复提交
        Long expireTime = debounceCache.get(submitKey);
        if (expireTime != null) {
            if (now < expireTime) {
                throw new JeecgBootException("请勿重复提交，请稍后再试");
            } else {
                debounceCache.remove(submitKey);
            }
        }

        // 设置过期时间（注解上配置，默认2000ms）
        debounceCache.put(submitKey, now + anno.expire());
    }

    /**
     * 生成防重key
     *
     * @return md5 key
     */
    private String genSubmitKey() {
        StringJoiner raw = new StringJoiner("|");

        //用户标识
        String user = "anonymous";
        String token = request.getHeader("api-auth");
        if (StrUtil.isNotBlank(token)) {
            // todo 解析token获取用户id
//            try {
//                LoginUser temp = JwtUtil.deToken(token);
//                user = temp.getId().toString();
//            } catch (Exception ignored) {
//            }
        }

        raw.add(user);
        //id
        raw.add(request.getRemoteAddr());
        //请求路径
        raw.add(request.getRequestURI());
        //请求参数
        String queryString = request.getQueryString();
        if (StrUtil.isNotBlank(queryString)) {
            raw.add(queryString);
        }
        return DigestUtil.md5Hex(raw.toString());
    }
}
