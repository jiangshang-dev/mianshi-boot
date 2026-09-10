package org.jeecg.modules.mall.controller.admin;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.api.vo.Result;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.common.aspect.annotation.AutoLog;
import org.jeecg.common.system.base.controller.JeecgController;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.common.util.IdGeneratorUtil;
import org.jeecg.modules.mall.entity.CoMallProduct;
import org.jeecg.modules.mall.service.CoMallCategoryService;
import org.jeecg.modules.mall.service.CoMallProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.Date;

@Slf4j
@Tag(name = "码上Offer-商城商品")
@RestController
@RequestMapping("/mianshi/mallProduct")
public class CoMallProductAdminController extends JeecgController<CoMallProduct, CoMallProductService> {

    @Autowired
    private CoMallCategoryService categoryService;

    @Operation(summary = "商城商品-分页列表")
    @GetMapping("/list")
    public Result<IPage<CoMallProduct>> list(CoMallProduct query,
                                             @RequestParam(name = "pageNo", defaultValue = "1") Integer pageNo,
                                             @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize,
                                             HttpServletRequest req) {
        QueryWrapper<CoMallProduct> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        IPage<CoMallProduct> page = service.page(new Page<>(pageNo, pageSize), qw);
        categoryService.fillNames(page.getRecords());
        return Result.OK(page);
    }

    @AutoLog(value = "商城商品-添加")
    @Operation(summary = "商城商品-添加")
    @PostMapping("/add")
    public Result<String> add(@RequestBody CoMallProduct entity) {
        fillDefaults(entity, true);
        service.save(entity);
        log.info("新增商城商品 id={} name={} pay={} goods={}", entity.getId(), entity.getName(), entity.getPayType(), entity.getGoodsType());
        return Result.OK("添加成功!");
    }

    @AutoLog(value = "商城商品-编辑")
    @Operation(summary = "商城商品-编辑")
    @RequestMapping(value = "/edit", method = {RequestMethod.PUT, RequestMethod.POST})
    public Result<String> edit(@RequestBody CoMallProduct entity) {
        fillDefaults(entity, false);
        service.updateById(entity);
        return Result.OK("编辑成功!");
    }

    @AutoLog(value = "商城商品-删除")
    @Operation(summary = "商城商品-删除")
    @DeleteMapping("/delete")
    public Result<String> delete(@RequestParam String id) {
        service.removeById(id);
        return Result.OK("删除成功!");
    }

    @AutoLog(value = "商城商品-批量删除")
    @Operation(summary = "商城商品-批量删除")
    @DeleteMapping("/deleteBatch")
    public Result<String> deleteBatch(@RequestParam String ids) {
        service.removeByIds(Arrays.asList(ids.split(",")));
        return Result.OK("批量删除成功!");
    }

    @Operation(summary = "商城商品-详情")
    @GetMapping("/queryById")
    public Result<CoMallProduct> queryById(@RequestParam String id) {
        CoMallProduct entity = service.getById(id);
        if (entity == null) {
            return Result.error("未找到对应数据");
        }
        categoryService.fillNames(java.util.Collections.singletonList(entity));
        return Result.OK(entity);
    }

    private void fillDefaults(CoMallProduct entity, boolean isAdd) {
        if (isAdd && StringUtils.isBlank(entity.getId())) {
            entity.setId(IdGeneratorUtil.getSnowflakeNextIdStr());
        }
        if (StringUtils.isBlank(entity.getGoodsType())) {
            entity.setGoodsType("virtual");
        }
        if (StringUtils.isBlank(entity.getPayType())) {
            entity.setPayType("points");
        }
        if (entity.getStatus() == null) {
            entity.setStatus(1);
        }
        if (entity.getSortNo() == null) {
            entity.setSortNo(0);
        }
        if (entity.getStock() == null) {
            entity.setStock(-1);
        }
        if (entity.getSoldCount() == null && isAdd) {
            entity.setSoldCount(0);
        }
        if (entity.getPointsPrice() == null) {
            entity.setPointsPrice(0);
        }
        if (entity.getPriceFen() == null) {
            entity.setPriceFen(0);
        }
        if (entity.getFreightFen() == null) {
            entity.setFreightFen(0);
        }
        if (entity.getMemberDays() == null || "physical".equals(entity.getGoodsType())
                || "pan".equals(entity.getGoodsType())) {
            entity.setMemberDays(0);
        }
        if (entity.getVipPointsFree() == null) {
            entity.setVipPointsFree(1);
        }
        if (StringUtils.isBlank(entity.getVipCashType())) {
            entity.setVipCashType("none");
        }
        if (!"free".equals(entity.getVipCashType()) && !"discount".equals(entity.getVipCashType())) {
            entity.setVipCashType("none");
        }
        if (entity.getVipDiscountPct() == null) {
            entity.setVipDiscountPct(80);
        }
        if ("discount".equals(entity.getVipCashType())
                && (entity.getVipDiscountPct() < 1 || entity.getVipDiscountPct() > 99)) {
            throw new JeecgBootException("会员折扣请填写 1-99，80 表示八折");
        }
        if ("pan".equals(entity.getGoodsType()) && StringUtils.isBlank(entity.getPanUrl())) {
            throw new JeecgBootException("网盘商品请填写网盘链接");
        }
        if ("both".equals(entity.getPayType())) {
            if (entity.getPointsPrice() == null || entity.getPointsPrice() <= 0) {
                throw new JeecgBootException("积分或现金支付时请填写积分价");
            }
            if (entity.getPriceFen() == null || entity.getPriceFen() <= 0) {
                throw new JeecgBootException("积分或现金支付时请填写现金价");
            }
        }
        Date now = new Date();
        if (isAdd) {
            entity.setCreateTime(now);
        }
        entity.setUpdateTime(now);
    }
}
