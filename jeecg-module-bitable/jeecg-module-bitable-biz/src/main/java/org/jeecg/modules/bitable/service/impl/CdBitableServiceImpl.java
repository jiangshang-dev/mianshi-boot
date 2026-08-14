package org.jeecg.modules.bitable.service.impl;

import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.bitable.entity.CdBitable;
import org.jeecg.modules.bitable.entity.CdBitableField;
import org.jeecg.modules.bitable.entity.CdBitableTable;
import org.jeecg.modules.bitable.entity.CdBitableView;
import org.jeecg.modules.bitable.mapper.CdBitableFieldMapper;
import org.jeecg.modules.bitable.mapper.CdBitableMapper;
import org.jeecg.modules.bitable.mapper.CdBitableTableMapper;
import org.jeecg.modules.bitable.mapper.CdBitableViewMapper;
import org.jeecg.modules.bitable.mongo.CdBitableRecord;
import org.jeecg.modules.bitable.mongo.CdBitableRecordRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 空白多维表格初始化 + 字段/记录 CRUD。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class CdBitableServiceImpl {

    private final CdBitableMapper bitableMapper;
    private final CdBitableTableMapper tableMapper;
    private final CdBitableFieldMapper fieldMapper;
    private final CdBitableViewMapper viewMapper;
    private final CdBitableRecordRepository recordRepository;

    /**
     * 根据云文档节点创建空白多维表格（一期仅空模板）。
     */
    @Transactional(rollbackFor = Exception.class)
    public CdBitable createBlank(String nodeId, String appName, String userId) {
        CdBitable app = new CdBitable();
        app.setNodeId(nodeId);
        app.setAppName(StrUtil.blankToDefault(appName, "未命名多维表格"));
        app.setCreateBy(userId);
        app.setCreateTime(new Date());
        bitableMapper.insert(app);

        CdBitableTable table = new CdBitableTable();
        table.setAppId(app.getId());
        table.setTableName("数据表");
        table.setSortNo(0);
        table.setCreateBy(userId);
        table.setCreateTime(new Date());
        tableMapper.insert(table);

        CdBitableField field = new CdBitableField();
        field.setTableId(table.getId());
        field.setFieldName("文本");
        field.setFieldKey("fld_" + IdUtil.getSnowflakeNextIdStr());
        field.setFieldType("text");
        field.setIsPrimary(1);
        field.setIsHidden(0);
        field.setSortNo(0);
        field.setCreateBy(userId);
        field.setCreateTime(new Date());
        fieldMapper.insert(field);

        CdBitableView view = new CdBitableView();
        view.setTableId(table.getId());
        view.setViewName("表格");
        view.setViewType("grid");
        view.setRowHeight("short");
        view.setIsDefault(1);
        view.setSortNo(0);
        view.setCreateBy(userId);
        view.setCreateTime(new Date());
        viewMapper.insert(view);

        // 默认 5 行空记录，贴近飞书新建体验
        for (int i = 0; i < 5; i++) {
            CdBitableRecord rec = new CdBitableRecord();
            rec.setAppId(app.getId());
            rec.setTableId(table.getId());
            Map<String, Object> fields = new HashMap<>();
            fields.put(field.getFieldKey(), "");
            rec.setFields(fields);
            rec.setSortNo(i + 1);
            rec.setCreateBy(userId);
            rec.setCreateTime(new Date());
            rec.setUpdateTime(new Date());
            rec.setDelFlag(0);
            recordRepository.save(rec);
        }
        log.info("创建空白多维表格 appId={} nodeId={}", app.getId(), nodeId);
        return app;
    }

    public Map<String, Object> loadByNode(String nodeId) {
        CdBitable app = bitableMapper.selectOne(new LambdaQueryWrapper<CdBitable>()
                .eq(CdBitable::getNodeId, nodeId).last("LIMIT 1"));
        if (app == null) {
            throw new JeecgBootException("多维表格不存在");
        }
        return loadSchema(app.getId());
    }

    public Map<String, Object> loadSchema(String appId) {
        CdBitable app = bitableMapper.selectById(appId);
        if (app == null) {
            throw new JeecgBootException("多维表格不存在");
        }
        List<CdBitableTable> tables = tableMapper.selectList(new LambdaQueryWrapper<CdBitableTable>()
                .eq(CdBitableTable::getAppId, appId).orderByAsc(CdBitableTable::getSortNo));
        Map<String, Object> result = new HashMap<>();
        result.put("app", app);
        result.put("tables", tables);
        if (!tables.isEmpty()) {
            String tableId = tables.get(0).getId();
            result.put("fields", fieldMapper.selectList(new LambdaQueryWrapper<CdBitableField>()
                    .eq(CdBitableField::getTableId, tableId).orderByAsc(CdBitableField::getSortNo)));
            result.put("views", viewMapper.selectList(new LambdaQueryWrapper<CdBitableView>()
                    .eq(CdBitableView::getTableId, tableId).orderByAsc(CdBitableView::getSortNo)));
            result.put("records", recordRepository.findByTableIdAndDelFlagOrderBySortNoAsc(tableId, 0));
            result.put("activeTableId", tableId);
        }
        return result;
    }

    public CdBitableField addField(String tableId, String fieldName, String fieldType, String userId) {
        CdBitableField field = new CdBitableField();
        field.setTableId(tableId);
        field.setFieldName(StrUtil.blankToDefault(fieldName, "文本"));
        field.setFieldKey("fld_" + IdUtil.getSnowflakeNextIdStr());
        field.setFieldType(StrUtil.blankToDefault(fieldType, "text"));
        field.setIsPrimary(0);
        field.setIsHidden(0);
        Long cnt = fieldMapper.selectCount(new LambdaQueryWrapper<CdBitableField>().eq(CdBitableField::getTableId, tableId));
        field.setSortNo(cnt == null ? 0 : cnt.intValue());
        field.setCreateBy(userId);
        field.setCreateTime(new Date());
        fieldMapper.insert(field);
        return field;
    }

    public CdBitableRecord addRecord(String appId, String tableId, Map<String, Object> fields, String userId) {
        CdBitableRecord rec = new CdBitableRecord();
        rec.setAppId(appId);
        rec.setTableId(tableId);
        rec.setFields(fields == null ? new HashMap<>() : fields);
        rec.setSortNo(9999);
        rec.setCreateBy(userId);
        rec.setCreateTime(new Date());
        rec.setUpdateTime(new Date());
        rec.setDelFlag(0);
        return recordRepository.save(rec);
    }

    public CdBitableRecord updateRecord(String recordId, Map<String, Object> fields) {
        CdBitableRecord rec = recordRepository.findById(recordId)
                .orElseThrow(() -> new JeecgBootException("记录不存在"));
        if (fields != null) {
            Map<String, Object> merged = rec.getFields() == null ? new HashMap<>() : new HashMap<>(rec.getFields());
            merged.putAll(fields);
            rec.setFields(merged);
        }
        rec.setUpdateTime(new Date());
        return recordRepository.save(rec);
    }

    public void deleteRecord(String recordId) {
        CdBitableRecord rec = recordRepository.findById(recordId)
                .orElseThrow(() -> new JeecgBootException("记录不存在"));
        rec.setDelFlag(1);
        rec.setUpdateTime(new Date());
        recordRepository.save(rec);
    }
}
