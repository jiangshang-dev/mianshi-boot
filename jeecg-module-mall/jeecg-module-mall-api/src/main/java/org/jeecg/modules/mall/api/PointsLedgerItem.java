package org.jeecg.modules.mall.api;

import lombok.Data;

@Data
public class PointsLedgerItem {
    private String id;
    private Integer changeAmount;
    private Integer balanceAfter;
    private String bizType;
    private String remark;
    private String createTime;
}
