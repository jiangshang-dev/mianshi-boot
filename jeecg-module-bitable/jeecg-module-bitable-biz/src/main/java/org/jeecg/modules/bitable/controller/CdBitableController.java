package org.jeecg.modules.bitable.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.jeecg.common.api.vo.Result;
import org.jeecg.modules.bitable.entity.CdBitable;
import org.jeecg.modules.bitable.entity.CdBitableField;
import org.jeecg.modules.bitable.mongo.CdBitableRecord;
import org.jeecg.modules.bitable.service.impl.CdBitableServiceImpl;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

/**
 * 多维表格 C 端 API。
 */
@Tag(name = "多维表格-C端")
@RestController
@RequestMapping("/bitable")
public class CdBitableController {

    @Resource
    private CdBitableServiceImpl bitableService;

    @Operation(summary = "按文档节点加载")
    @GetMapping("/byNode/{nodeId}")
    public Result<Map<String, Object>> byNode(@PathVariable String nodeId) {
        return Result.OK(bitableService.loadByNode(nodeId));
    }

    @Operation(summary = "空白应用初始化（docs 创建节点后调用）")
    @PostMapping("/blank")
    public Result<CdBitable> blank(@RequestParam String nodeId,
                                   @RequestParam(required = false) String appName,
                                   @RequestParam(defaultValue = "0") String userId) {
        return Result.OK(bitableService.createBlank(nodeId, appName, userId));
    }

    @Operation(summary = "添加字段")
    @PostMapping("/field")
    public Result<CdBitableField> addField(@RequestParam String tableId,
                                           @RequestParam(required = false) String fieldName,
                                           @RequestParam(required = false) String fieldType,
                                           @RequestParam(defaultValue = "0") String userId) {
        return Result.OK(bitableService.addField(tableId, fieldName, fieldType, userId));
    }

    @Operation(summary = "添加记录")
    @PostMapping("/record")
    public Result<CdBitableRecord> addRecord(@RequestParam String appId,
                                             @RequestParam String tableId,
                                             @RequestBody(required = false) Map<String, Object> fields,
                                             @RequestParam(defaultValue = "0") String userId) {
        return Result.OK(bitableService.addRecord(appId, tableId, fields, userId));
    }

    @Operation(summary = "更新记录")
    @PutMapping("/record/{id}")
    public Result<CdBitableRecord> updateRecord(@PathVariable String id, @RequestBody Map<String, Object> fields) {
        return Result.OK(bitableService.updateRecord(id, fields));
    }

    @Operation(summary = "删除记录")
    @DeleteMapping("/record/{id}")
    public Result<String> deleteRecord(@PathVariable String id) {
        bitableService.deleteRecord(id);
        return Result.OK("ok");
    }
}
