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
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class WxMpConfigService {

    private final WxMpConfigMapper wxMpConfigMapper;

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
        WxMpConfigVo vo = new WxMpConfigVo();
        vo.setAppId(row == null ? "" : StrUtil.blankToDefault(StrUtil.trim(row.getAppId()), ""));
        vo.setAppSecret(row == null ? "" : StrUtil.blankToDefault(StrUtil.trim(row.getAppSecret()), ""));
        vo.setSecretSet(row != null && StrUtil.isNotBlank(row.getAppSecret()));
        vo.setSource(usingTenant(row) ? "tenant" : "empty");
        return vo;
    }

    public WxMpConfigVo save(WxMpConfigSaveReq req) {
        WxMpConfig row = findRow();
        boolean clear = req != null && Boolean.TRUE.equals(req.getClearSecret());
        if (clear) {
            if (row != null) {
                wxMpConfigMapper.deleteById(row.getId());
            }
            return current();
        }
        String appId = req == null ? "" : StrUtil.trim(req.getAppId());
        String secret = req == null ? "" : StrUtil.trim(req.getAppSecret());
        String storedSecret = row == null ? null : row.getAppSecret();
        if (StrUtil.isNotBlank(secret)) {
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
                .eq(WxMpConfig::getTenantId, currentTenantId())
                .set(WxMpConfig::getAppId, storedAppId)
                .set(WxMpConfig::getAppSecret, storedSecret));
        return current();
    }

    public MpCredential credential() {
        WxMpConfig row = findRow();
        String appId = row == null ? "" : StrUtil.trim(row.getAppId());
        String secret = row == null ? "" : StrUtil.trim(row.getAppSecret());
        if (StrUtil.isBlank(appId) || StrUtil.isBlank(secret)) {
            throw new JeecgBootException("请先在「公众号配置」填写本租户的 AppID 和 AppSecret");
        }
        return new MpCredential(appId, secret);
    }

    private WxMpConfig findRow() {
        return wxMpConfigMapper.selectOne(Wrappers.<WxMpConfig>lambdaQuery()
                .eq(WxMpConfig::getTenantId, currentTenantId())
                .last("limit 1"));
    }

    private boolean usingTenant(WxMpConfig row) {
        return row != null && (StrUtil.isNotBlank(row.getAppId()) || StrUtil.isNotBlank(row.getAppSecret()));
    }

    public record MpCredential(String appId, String appSecret) {
    }
}
