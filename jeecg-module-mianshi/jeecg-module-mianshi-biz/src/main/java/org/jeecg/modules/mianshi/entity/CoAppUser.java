package org.jeecg.modules.mianshi.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;
import org.jeecgframework.poi.excel.annotation.Excel;

import java.io.Serializable;

/**
 * App 登录用户。华为账号实际写入 {@code co_user}，不是空的 {@code co_app_user}。
 */
@Data
@TableName("co_user")
@Schema(description = "App端用户")
public class CoAppUser implements Serializable {
    @TableId(type = IdType.ASSIGN_ID)
    private String id;
    @Excel(name = "用户名", width = 24)
    private String username;
    @Excel(name = "昵称", width = 16)
    private String nickname;
    @Excel(name = "头像", width = 30)
    private String avatar;
    @Excel(name = "手机号", width = 16)
    private String phone;
    private String email;
    @Excel(name = "注册来源", width = 12)
    private String registerSource;
    @Excel(name = "最近登录端", width = 12)
    private String clientSource;
    @Excel(name = "登录设备", width = 20)
    private String loginDevice;
    @Excel(name = "登录IP", width = 16)
    private String ipAddress;
    @Excel(name = "状态", width = 10)
    private Integer status;
    @Excel(name = "AI开关", width = 10)
    private Integer aiEnabled;
    @Excel(name = "AI违规次数", width = 12)
    private Integer aiViolateCount;
    @Excel(name = "评论开关", width = 10)
    private Integer commentEnabled;
    @Excel(name = "评论违规次数", width = 12)
    private Integer commentViolateCount;
    @Excel(name = "专栏评论开关", width = 12)
    private Integer blogCommentEnabled;
    @Excel(name = "专栏违规次数", width = 12)
    private Integer blogViolateCount;
    @Excel(name = "广场发帖开关", width = 12)
    private Integer forumPostEnabled;
    @Excel(name = "广场违规次数", width = 12)
    private Integer forumViolateCount;
    @Excel(name = "会员状态", width = 10)
    @Schema(description = "0非会员 1有效 2已过期")
    private Integer memberStatus;
    @Excel(name = "会员到期时间", width = 20)
    @Schema(description = "毫秒时间戳，0=永久")
    private Long memberExpireTime;
    @Excel(name = "会员等级", width = 14)
    @Schema(description = "套餐编码 month/quarter/year/lifetime")
    private String memberPlanCode;
    @Excel(name = "积分", width = 10)
    private Integer points;
    @Excel(name = "创建时间", width = 20)
    private Long createTime;
    private Long updateTime;
}
