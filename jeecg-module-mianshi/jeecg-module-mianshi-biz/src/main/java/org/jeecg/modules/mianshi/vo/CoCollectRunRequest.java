package org.jeecg.modules.mianshi.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
@Schema(description = "智能采集：知识库素材 + 额外截图，由大模型生成题库")
public class CoCollectRunRequest {

    @Schema(description = "分区编码")
    private String groupName;

    @Schema(description = "目标分类 ID，必填")
    private String categoryId;

    @Schema(description = "知识库素材 ID")
    private List<String> materialIds = new ArrayList<>();

    @Schema(description = "额外上传的截图，Jeecg JUpload 逗号分隔地址")
    private String extraFiles;

    @Schema(description = "最多入库题数，默认 20，上限 80")
    private Integer limitNum;

    @Schema(description = "每题追问数量，默认 3")
    private Integer followUpNum;

    @Schema(description = "从素材提取原题，默认 true")
    private Boolean extractFromMaterial;

    @Schema(description = "根据素材扩展新题，默认 true")
    private Boolean expandFromMaterial;

    @Schema(description = "入库状态，默认 0 下架")
    private Integer publishStatus;
}
