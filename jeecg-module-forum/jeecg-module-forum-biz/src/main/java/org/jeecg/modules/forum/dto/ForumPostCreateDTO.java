package org.jeecg.modules.forum.dto;

import lombok.Data;
import org.jeecg.modules.resource.api.model.PanLinkDTO;

import java.util.List;

@Data
public class ForumPostCreateDTO {
    private String categoryId;
    private String title;
    private String content;
    private List<String> images;
    /** 网盘链接，null 表示不修改 */
    private List<PanLinkDTO> panLinks;
}
