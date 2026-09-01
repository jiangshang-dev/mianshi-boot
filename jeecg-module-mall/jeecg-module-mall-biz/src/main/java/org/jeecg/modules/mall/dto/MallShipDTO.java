package org.jeecg.modules.mall.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

@Data
@Schema(description = "商城发货")
public class MallShipDTO {
    private String logisticsCompany;
    private String logisticsNo;
    private String adminRemark;
}
