package org.jeecg.modules.mall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "提交商城订单")
public class MallOrderCreateDTO {
    private String productId;
    private Integer quantity;
    private String addressId;
    private String remark;
    @Schema(description = "商品 payType=both 时必填 points/cash")
    private String payType;
}
