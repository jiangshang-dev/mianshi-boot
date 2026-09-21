package org.jeecg.modules.weixin.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.weixin.service.WechatMpClient;
import org.jeecg.modules.weixin.service.WxArticleService;
import org.jeecg.modules.weixin.service.WxMpConfigService;
import org.jeecg.modules.weixin.vo.WxMpConfigSaveReq;
import org.jeecg.modules.weixin.vo.WxMpConfigVo;
import org.jeecg.modules.weixin.entity.WxArticle;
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

    @Operation(summary = "写入公众号草稿箱")
    @PostMapping("/article/draft")
    public Result<WxArticle> draft(@RequestParam String title,
                                   @RequestParam(required = false) String author,
                                   @RequestParam(required = false) String digest,
                                   @RequestParam String content,
                                   @RequestParam(required = false) String contentMd,
                                   @RequestParam("cover") MultipartFile cover) {
        return Result.OK(wxArticleService.publishDraft(title, author, digest, content, contentMd, cover));
    }
}
