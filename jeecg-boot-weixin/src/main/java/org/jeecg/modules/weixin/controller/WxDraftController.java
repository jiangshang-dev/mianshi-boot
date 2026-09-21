package org.jeecg.modules.weixin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.weixin.service.WechatMpClient;
import org.jeecg.modules.weixin.service.WxArticleService;
import org.jeecg.modules.weixin.service.WxMpConfigService;
import org.jeecg.modules.weixin.vo.WxArticleStashReq;
import org.jeecg.modules.weixin.vo.WxMpConfigSaveReq;
import org.jeecg.modules.weixin.vo.WxMpConfigVo;
import org.jeecg.modules.weixin.entity.WxArticle;
import org.jeecg.modules.weixin.entity.WxIndustry;
import org.jeecg.modules.weixin.entity.WxTemplate;
import org.jeecg.modules.weixin.service.WxIndustryService;
import org.jeecg.modules.weixin.service.WxTemplateService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Tag(name = "公众号草稿")
@RestController
@RequestMapping("/weixin")
@RequiredArgsConstructor
public class WxDraftController {

    private final WxMpConfigService wxMpConfigService;
    private final WxArticleService wxArticleService;
    private final WechatMpClient wechatMpClient;
    private final WxTemplateService wxTemplateService;
    private final WxIndustryService wxIndustryService;

    @Operation(summary = "当前租户公众号配置")
    @GetMapping("/mp/config")
    public Result<WxMpConfigVo> config() {
        return Result.OK(wxMpConfigService.current());
    }

    @Operation(summary = "保存当前租户公众号配置")
    @PostMapping("/mp/config")
    public Result<WxMpConfigVo> saveConfig(@RequestBody WxMpConfigSaveReq req) {
        return Result.OK(wxMpConfigService.save(req));
    }

    @Operation(summary = "发送记录")
    @GetMapping("/article/list")
    public Result<List<WxArticle>> list() {
        return Result.OK(wxArticleService.latest());
    }

    @Operation(summary = "文章详情")
    @GetMapping("/article/{id}")
    public Result<WxArticle> detail(@PathVariable String id) {
        return Result.OK(wxArticleService.getById(id));
    }

    @Operation(summary = "上传正文图片到微信")
    @PostMapping("/article/image")
    public Result<Map<String, String>> image(@RequestParam("file") MultipartFile file) {
        Map<String, String> data = new LinkedHashMap<>();
        data.put("url", wechatMpClient.uploadContentImage(file));
        return Result.OK(data);
    }

    @Operation(summary = "暂存文章，不提交公众号")
    @PostMapping("/article/stash")
    public Result<WxArticle> stash(@RequestBody WxArticleStashReq req) {
        return Result.OK(wxArticleService.stash(req));
    }

    @Operation(summary = "写入公众号草稿箱")
    @PostMapping("/article/draft")
    public Result<WxArticle> draft(@RequestParam(required = false) String articleId,
                                   @RequestParam String title,
                                   @RequestParam(required = false) String author,
                                   @RequestParam(required = false) String digest,
                                   @RequestParam String content,
                                   @RequestParam(required = false) String contentMd,
                                   @RequestParam("cover") MultipartFile cover) {
        return Result.OK(wxArticleService.publishDraft(articleId, title, author, digest, content, contentMd, cover));
    }

    @Operation(summary = "模板库")
    @GetMapping("/template/list")
    public Result<List<WxTemplate>> templates(@RequestParam(required = false) String industry,
                                              @RequestParam(required = false) String name,
                                              @RequestParam(required = false) String title) {
        return Result.OK(wxTemplateService.listAll(industry, name, title));
    }

    @Operation(summary = "可引用的模板")
    @GetMapping("/template/enabled")
    public Result<List<WxTemplate>> enabledTemplates() {
        return Result.OK(wxTemplateService.listEnabled());
    }

    @Operation(summary = "保存模板")
    @PostMapping("/template/save")
    public Result<WxTemplate> saveTemplate(@RequestBody WxTemplate template) {
        return Result.OK(wxTemplateService.save(template));
    }

    @Operation(summary = "删除模板")
    @DeleteMapping("/template/{id}")
    public Result<String> deleteTemplate(@PathVariable String id) {
        wxTemplateService.delete(id);
        return Result.OK("已删除");
    }

    @Operation(summary = "批量删除模板")
    @PostMapping("/template/deleteBatch")
    public Result<String> deleteTemplates(@RequestBody List<String> ids) {
        wxTemplateService.deleteBatch(ids);
        return Result.OK("已删除");
    }

    @Operation(summary = "行业列表")
    @GetMapping("/industry/list")
    public Result<List<WxIndustry>> industries() {
        return Result.OK(wxIndustryService.listAll());
    }

    @Operation(summary = "保存行业")
    @PostMapping("/industry/save")
    public Result<WxIndustry> saveIndustry(@RequestBody WxIndustry industry) {
        return Result.OK(wxIndustryService.save(industry));
    }

    @Operation(summary = "删除行业")
    @DeleteMapping("/industry/{id}")
    public Result<String> deleteIndustry(@PathVariable String id) {
        wxIndustryService.delete(id);
        return Result.OK("已删除");
    }

    @Operation(summary = "导入模板")
    @PostMapping("/template/import")
    public Result<Integer> importTemplates(@RequestBody List<WxTemplate> templates) {
        return Result.OK(wxTemplateService.importTemplates(templates));
    }
}
