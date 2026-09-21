package org.jeecg.modules.weixin.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import lombok.RequiredArgsConstructor;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.weixin.entity.WxArticle;
import org.jeecg.modules.weixin.mapper.WxArticleMapper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@Service
@RequiredArgsConstructor
public class WxArticleService {

    private final WxArticleMapper wxArticleMapper;
    private final WechatMpClient wechatMpClient;
    private final WxMpConfigService wxMpConfigService;

    public List<WxArticle> latest() {
        return wxArticleMapper.selectList(Wrappers.lambdaQuery(WxArticle.class)
                .orderByDesc(WxArticle::getCreateTime)
                .last("limit 50"));
    }

    public WxArticle getById(String id) {
        WxArticle article = wxArticleMapper.selectById(id);
        if (article == null) {
            throw new JeecgBootException("文章不存在");
        }
        return article;
    }

    public String uploadContentImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new JeecgBootException("请选择图片");
        }
        return wechatMpClient.uploadContentImage(file);
    }

    public WxArticle publishDraft(String title, String author, String digest, String content, String contentMd, MultipartFile cover) {
        String name = StrUtil.trim(title);
        String html = StrUtil.trim(content);
        if (StrUtil.isBlank(name)) {
            throw new JeecgBootException("请填写标题");
        }
        if (name.length() > 64) {
            throw new JeecgBootException("标题不能超过 64 个字");
        }
        if (StrUtil.isBlank(html)) {
            throw new JeecgBootException("请填写正文");
        }
        if (html.length() > 20000) {
            throw new JeecgBootException("正文不能超过 2 万字符");
        }
        if (cover == null || cover.isEmpty()) {
            throw new JeecgBootException("请上传封面");
        }
        String authorName = StrUtil.sub(StrUtil.trim(author), 0, 16);
        String plain = html.replaceAll("<[^>]+>", "");
        String summary = StrUtil.sub(StrUtil.blankToDefault(StrUtil.trim(digest), StrUtil.sub(plain, 0, 54)), 0, 120);

        WxArticle article = new WxArticle();
        article.setTenantId(wxMpConfigService.currentTenantId());
        article.setTitle(name);
        article.setAuthor(authorName);
        article.setDigest(summary);
        article.setContent(html);
        article.setContentMd(StrUtil.nullToEmpty(contentMd));
        article.setStatus(0);
        wxArticleMapper.insert(article);
        try {
            String thumbMediaId = wechatMpClient.uploadCover(cover);
            String draftMediaId = wechatMpClient.addDraft(name, authorName, summary, html, thumbMediaId);
            article.setThumbMediaId(thumbMediaId);
            article.setDraftMediaId(draftMediaId);
            article.setStatus(1);
            article.setSyncMessage("已写入公众号草稿箱");
        } catch (RuntimeException ex) {
            article.setStatus(2);
            article.setSyncMessage(StrUtil.sub(ex.getMessage(), 0, 500));
            wxArticleMapper.updateById(article);
            throw ex;
        }
        wxArticleMapper.updateById(article);
        return article;
    }
}
