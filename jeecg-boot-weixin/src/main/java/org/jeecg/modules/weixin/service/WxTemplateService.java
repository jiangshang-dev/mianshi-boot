package org.jeecg.modules.weixin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.weixin.entity.WxTemplate;
import org.jeecg.modules.weixin.mapper.WxTemplateMapper;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WxTemplateService {

    private final WxTemplateMapper wxTemplateMapper;
    private final WxMpConfigService wxMpConfigService;
    private final WxIndustryService wxIndustryService;

    public List<WxTemplate> listAll(String industry, String name, String title) {
        return wxTemplateMapper.selectList(Wrappers.lambdaQuery(WxTemplate.class)
                .eq(StrUtil.isNotBlank(industry), WxTemplate::getIndustry, StrUtil.trim(industry))
                .like(StrUtil.isNotBlank(name), WxTemplate::getName, StrUtil.trim(name))
                .like(StrUtil.isNotBlank(title), WxTemplate::getTitle, StrUtil.trim(title))
                .orderByAsc(WxTemplate::getSortNum)
                .orderByDesc(WxTemplate::getCreateTime));
    }

    public List<WxTemplate> listEnabled() {
        return wxTemplateMapper.selectList(Wrappers.lambdaQuery(WxTemplate.class)
                .eq(WxTemplate::getStatus, 1)
                .orderByAsc(WxTemplate::getSortNum)
                .orderByDesc(WxTemplate::getCreateTime));
    }

    public WxTemplate save(WxTemplate input) {
        String name = StrUtil.trim(input == null ? null : input.getName());
        String content = StrUtil.trim(input == null ? null : input.getContentMd());
        if (StrUtil.isBlank(name)) {
            throw new JeecgBootException("请填写模板名称");
        }
        if (StrUtil.isBlank(content)) {
            throw new JeecgBootException("请填写模板正文");
        }
        String industry = StrUtil.trim(input.getIndustry());
        if (StrUtil.isBlank(industry)) {
            throw new JeecgBootException("请选择行业");
        }
        wxIndustryService.ensure(industry);
        WxTemplate row = null;
        if (input != null && StrUtil.isNotBlank(input.getId())) {
            row = wxTemplateMapper.selectById(input.getId());
        }
        if (row == null) {
            row = new WxTemplate();
            row.setTenantId(wxMpConfigService.currentTenantId());
        }
        row.setIndustry(industry);
        row.setName(StrUtil.sub(name, 0, 64));
        row.setTitle(StrUtil.sub(StrUtil.trim(input.getTitle()), 0, 64));
        row.setDigest(StrUtil.sub(StrUtil.trim(input.getDigest()), 0, 120));
        row.setContentMd(content);
        row.setSortNum(input.getSortNum() == null ? 0 : input.getSortNum());
        row.setStatus(input.getStatus() != null && input.getStatus() == 0 ? 0 : 1);
        if (StrUtil.isBlank(row.getId())) {
            wxTemplateMapper.insert(row);
        } else {
            wxTemplateMapper.updateById(row);
        }
        return row;
    }

    public void delete(String id) {
        if (wxTemplateMapper.selectById(id) == null) {
            throw new JeecgBootException("模板不存在");
        }
        wxTemplateMapper.deleteById(id);
    }

    public void deleteBatch(List<String> ids) {
        if (ids == null || ids.isEmpty()) {
            throw new JeecgBootException("请选择要删除的模板");
        }
        wxTemplateMapper.delete(Wrappers.lambdaQuery(WxTemplate.class).in(WxTemplate::getId, ids));
    }

    public int importTemplates(List<WxTemplate> items) {
        if (items == null || items.isEmpty()) {
            return 0;
        }
        int added = 0;
        int sort = 10;
        for (WxTemplate item : items) {
            if (item == null || StrUtil.isBlank(item.getName()) || StrUtil.isBlank(item.getContentMd())) {
                continue;
            }
            String industry = StrUtil.blankToDefault(StrUtil.trim(item.getIndustry()), "通用");
            wxIndustryService.ensure(industry);
            String name = StrUtil.trim(item.getName());
            Long exists = wxTemplateMapper.selectCount(Wrappers.lambdaQuery(WxTemplate.class)
                    .eq(WxTemplate::getIndustry, industry)
                    .eq(WxTemplate::getName, name));
            if (exists != null && exists > 0) {
                continue;
            }
            item.setId(null);
            item.setIndustry(industry);
            item.setName(name);
            if (item.getSortNum() == null) {
                item.setSortNum(sort);
            }
            item.setStatus(1);
            save(item);
            added++;
            sort += 10;
        }
        return added;
    }
}
