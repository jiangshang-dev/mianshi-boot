package org.jeecg.modules.weixin.vo;

import lombok.Data;

@Data
public class WxArticleStashReq {
    private String id;
    private String title;
    private String author;
    private String digest;
    private String content;
    private String contentMd;
}
