package org.jeecg.modules.weixin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.weixin.entity.WxIndustry;
import org.jeecg.modules.weixin.entity.WxTemplate;
import org.jeecg.modules.weixin.mapper.WxIndustryMapper;
import org.jeecg.modules.weixin.mapper.WxTemplateMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WxIndustryService {

    private final WxIndustryMapper wxIndustryMapper;
    private final WxTemplateMapper wxTemplateMapper;
    private final WxMpConfigService wxMpConfigService;

    public List<WxIndustry> listAll() {
        return wxIndustryMapper.selectList(Wrappers.lambdaQuery(WxIndustry.class)
                .orderByAsc(WxIndustry::getSortNum)
                .orderByAsc(WxIndustry::getName));
    }

    public WxIndustry save(WxIndustry input) {
        String name = StrUtil.trim(input == null ? null : input.getName());
        if (StrUtil.isBlank(name)) {
            throw new JeecgBootException("请填写行业名称");
        }
        name = StrUtil.sub(name, 0, 32);
        WxIndustry row = null;
        if (input != null && StrUtil.isNotBlank(input.getId())) {
            row = wxIndustryMapper.selectById(input.getId());
        }
        Long same = wxIndustryMapper.selectCount(Wrappers.lambdaQuery(WxIndustry.class)
                .eq(WxIndustry::getName, name)
                .ne(row != null && StrUtil.isNotBlank(row.getId()), WxIndustry::getId, row == null ? "" : row.getId()));
        if (same != null && same > 0) {
            throw new JeecgBootException("行业已存在");
        }
        if (row == null) {
            row = new WxIndustry();
            row.setTenantId(wxMpConfigService.currentTenantId());
        } else if (!name.equals(row.getName())) {
            wxTemplateMapper.update(null, Wrappers.lambdaUpdate(WxTemplate.class)
                    .eq(WxTemplate::getIndustry, row.getName())
                    .set(WxTemplate::getIndustry, name));
        }
        row.setName(name);
        row.setSortNum(input.getSortNum() == null ? 0 : input.getSortNum());
        if (StrUtil.isBlank(row.getId())) {
            wxIndustryMapper.insert(row);
        } else {
            wxIndustryMapper.updateById(row);
        }
        return row;
    }

    public void delete(String id) {
        WxIndustry row = wxIndustryMapper.selectById(id);
        if (row == null) {
            throw new JeecgBootException("行业不存在");
        }
        Long used = wxTemplateMapper.selectCount(Wrappers.lambdaQuery(WxTemplate.class)
                .eq(WxTemplate::getIndustry, row.getName()));
        if (used != null && used > 0) {
            throw new JeecgBootException("该行业下还有模板，请先调整模板行业再删除");
        }
        wxIndustryMapper.deleteById(id);
    }

    public void ensure(String name) {
        String value = StrUtil.trim(name);
        if (StrUtil.isBlank(value)) {
            return;
        }
        Long exists = wxIndustryMapper.selectCount(Wrappers.lambdaQuery(WxIndustry.class).eq(WxIndustry::getName, value));
        if (exists != null && exists > 0) {
            return;
        }
        WxIndustry row = new WxIndustry();
        row.setTenantId(wxMpConfigService.currentTenantId());
        row.setName(StrUtil.sub(value, 0, 32));
        row.setSortNum(0);
        wxIndustryMapper.insert(row);
    }
}
