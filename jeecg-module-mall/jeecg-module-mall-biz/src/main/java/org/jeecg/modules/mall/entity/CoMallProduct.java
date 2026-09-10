package org.jeecg.modules.mall.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;
import org.springframework.format.annotation.DateTimeFormat;

import java.io.Serializable;
import java.util.Date;

@Data
@TableName("co_mall_product")
@Schema(description = "商城商品")
@JsonInclude(JsonInclude.Include.NON_NULL)
public class CoMallProduct implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    private String createBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    private String updateBy;
    @JsonFormat(timezone = "GMT+8", pattern = "yyyy-MM-dd HH:mm:ss")
    @DateTimeFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date updateTime;
    @Excel(name = "名称", width = 20)
    private String name;
    @Excel(name = "卖点", width = 24)
    private String subtitle;
    private String coverUrl;
    private String images;
    private String detail;
    @Excel(name = "分类", width = 16)
    private String categoryId;
    @TableField(exist = false)
    @Schema(description = "分类名称，列表接口回填")
    private String categoryName;
    @Excel(name = "形态", width = 12)
    @Schema(description = "virtual/physical/pan")
    private String goodsType;
    @Excel(name = "支付", width = 12)
    @Schema(description = "points/cash/both")
    private String payType;
    @Excel(name = "积分价", width = 10)
    private Integer pointsPrice;
    @Excel(name = "现金分", width = 10)
    private Integer priceFen;
    private Integer originalPriceFen;
    private Integer freightFen;
    @Excel(name = "库存", width = 10)
    private Integer stock;
    private Integer soldCount;
    private String iapProductId;
    @TableField(exist = false)
    @Schema(description = "consumable / nonrenew_sub，按商品形态推断")
    private String iapType;
    private String virtualHint;
    @Excel(name = "会员天数", width = 10)
    @Schema(description = "虚拟商品兑换会员天数，0表示非会员商品")
    private Integer memberDays;
    @Schema(description = "1会员积分兑换免费")
    private Integer vipPointsFree;
    @Schema(description = "none原价/free免费/discount折扣")
    private String vipCashType;
    @Schema(description = "折后百分比，80=八折")
    private Integer vipDiscountPct;
    @TableField(exist = false)
    private Boolean vipActive;
    @TableField(exist = false)
    private Integer effectivePointsPrice;
    @TableField(exist = false)
    private Integer effectivePriceFen;
    @Schema(description = "网盘链接，仅后台可见，付款后写入订单")
    private String panUrl;
    @Schema(description = "网盘提取码")
    private String panCode;
    private Integer sortNo;
    @Excel(name = "状态", width = 8)
    private Integer status;
    private String remark;
}
