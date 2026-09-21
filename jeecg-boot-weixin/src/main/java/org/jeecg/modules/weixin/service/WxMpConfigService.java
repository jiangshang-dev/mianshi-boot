package org.jeecg.modules.weixin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.config.TenantContext;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.util.oConvertUtils;
import org.jeecg.modules.weixin.entity.WxMpConfig;
import org.jeecg.modules.weixin.mapper.WxMpConfigMapper;
import org.jeecg.modules.weixin.vo.WxMpConfigSaveReq;
import org.jeecg.modules.weixin.vo.WxMpConfigVo;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WxMpConfigService {

    private final WxMpConfigMapper wxMpConfigMapper;

    @Value("${weixin.mp.app-id:}")
    private String defaultAppId;

    @Value("${weixin.mp.app-secret:}")
    private String defaultAppSecret;

    public int currentTenantId() {
        String tenantId = TenantContext.getTenant();
        if (oConvertUtils.isEmpty(tenantId)) {
            return 0;
        }
        try {
            return Integer.parseInt(tenantId);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    public WxMpConfigVo current() {
        WxMpConfig row = findRow();
        MpCredential credential = resolve(row);
        WxMpConfigVo vo = new WxMpConfigVo();
        vo.setAppId(credential.appId());
        vo.setAppSecret(credential.appSecret());
        vo.setSecretSet(row != null && StrUtil.isNotBlank(row.getAppSecret()));
        vo.setSource(usingTenant(row) ? "tenant" : "default");
        vo.setDefaultAppId(StrUtil.blankToDefault(defaultAppId, ""));
        return vo;
    }

    public WxMpConfigVo save(WxMpConfigSaveReq req) {
        WxMpConfig row = findRow();
        String appId = req == null ? "" : StrUtil.trim(req.getAppId());
        String secret = req == null ? "" : StrUtil.trim(req.getAppSecret());
        boolean clearSecret = req != null && Boolean.TRUE.equals(req.getClearSecret());
        String storedSecret = row == null ? null : row.getAppSecret();
        if (clearSecret) {
            storedSecret = null;
        } else if (StrUtil.isNotBlank(secret)) {
            storedSecret = secret;
        }
        String storedAppId = StrUtil.blankToDefault(appId, null);
        if (StrUtil.isBlank(storedAppId) && StrUtil.isBlank(storedSecret)) {
            if (row != null) {
                wxMpConfigMapper.deleteById(row.getId());
            }
            return current();
        }
        if (row == null) {
            row = new WxMpConfig();
            row.setTenantId(currentTenantId());
            row.setAppId(storedAppId);
            row.setAppSecret(storedSecret);
            wxMpConfigMapper.insert(row);
            return current();
        }
        wxMpConfigMapper.update(null, Wrappers.<WxMpConfig>lambdaUpdate()
                .eq(WxMpConfig::getId, row.getId())
                .set(WxMpConfig::getAppId, storedAppId)
                .set(WxMpConfig::getAppSecret, storedSecret));
        return current();
    }

    public MpCredential credential() {
        MpCredential credential = resolve(findRow());
        if (StrUtil.isBlank(credential.appId()) || StrUtil.isBlank(credential.appSecret())) {
            throw new JeecgBootException("请先在「公众号配置」填写 AppID 和 AppSecret，或在配置文件 weixin.mp 中提供默认值");
        }
        return credential;
    }

    private WxMpConfig findRow() {
        return wxMpConfigMapper.selectOne(Wrappers.lambdaQuery(WxMpConfig.class).last("limit 1"));
    }

    private MpCredential resolve(WxMpConfig row) {
        String appId = row == null ? "" : StrUtil.trim(row.getAppId());
        String secret = row == null ? "" : StrUtil.trim(row.getAppSecret());
        if (StrUtil.isBlank(appId)) {
            appId = StrUtil.trim(defaultAppId);
        }
        if (StrUtil.isBlank(secret)) {
            secret = StrUtil.trim(defaultAppSecret);
        }
        return new MpCredential(appId, secret);
    }

    private boolean usingTenant(WxMpConfig row) {
        return row != null && (StrUtil.isNotBlank(row.getAppId()) || StrUtil.isNotBlank(row.getAppSecret()));
    }

    public record MpCredential(String appId, String appSecret) {
    }
}
