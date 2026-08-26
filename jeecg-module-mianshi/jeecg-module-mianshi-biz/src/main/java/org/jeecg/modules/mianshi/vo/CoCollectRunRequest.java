package org.jeecg.modules.mianshi.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "智能采集请求：结果一律写入所选分类")
public class CoCollectRunRequest {

    @Schema(description = "分区编码")
    private String groupName;

    @Schema(description = "目标分类 ID，必填")
    private String categoryId;

    @Schema(description = "数据源：github / leetcode / nowcoder / csdn，采集结果直接入库")
    private List<String> sources;

    @Schema(description = "关键词，留空则用分类名检索")
    private String keyword;

    @Schema(description = "每个来源最多条数，默认 30，上限 80")
    private Integer limitNum;

    @Schema(description = "入库状态，默认 0 下架")
    private Integer publishStatus;
}
