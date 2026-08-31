package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.exception.JeecgBootException;
import org.jeecg.modules.mianshi.entity.CoQuestionReport;
import org.jeecg.modules.mianshi.mapper.CoQuestionReportMapper;
import org.jeecg.modules.mianshi.util.MianshiIds;
import org.jeecg.modules.mianshi.vo.QuestionReportSubmitRequest;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.Set;

@Slf4j
@Service
public class CoQuestionReportService extends ServiceImpl<CoQuestionReportMapper, CoQuestionReport> {

    private static final Set<String> TYPES = Set.of("答案有误", "题干不清", "内容过时", "错别字", "其他");

    public CoQuestionReport submit(QuestionReportSubmitRequest req) {
        if (req == null || StringUtils.isBlank(req.getUserId())) {
            throw new JeecgBootException("请先登录");
        }
        if (StringUtils.isBlank(req.getQuestionId())) {
            throw new JeecgBootException("题目不能为空");
        }
        String type = StringUtils.trimToEmpty(req.getReportType());
        if (!TYPES.contains(type)) {
            throw new JeecgBootException("请选择问题类型");
        }
        String content = StringUtils.trimToEmpty(req.getContent());
        if (content.length() < 4) {
            throw new JeecgBootException("请写明哪里不对");
        }
        if (content.length() > 2000) {
            throw new JeecgBootException("说明不能超过2000字");
        }
        CoQuestionReport row = new CoQuestionReport();
        row.setId(MianshiIds.snowflake());
        row.setUserId(req.getUserId().trim());
        row.setQuestionId(req.getQuestionId().trim());
        row.setQuestionTitle(StringUtils.abbreviate(StringUtils.defaultString(req.getQuestionTitle()), 500));
        row.setReportType(type);
        row.setContent(content);
        row.setContact(StringUtils.abbreviate(StringUtils.trimToEmpty(req.getContact()), 128));
        row.setStatus(0);
        Date now = new Date();
        row.setCreateTime(now);
        row.setUpdateTime(now);
        save(row);
        log.info("题目纠错已入库 id={} question={} type={} user={}",
                row.getId(), row.getQuestionId(), type, row.getUserId());
        return row;
    }

    public void updateStatus(String id, Integer status, String remark) {
        if (StringUtils.isBlank(id)) {
            throw new JeecgBootException("记录不存在");
        }
        if (status == null || status < 0 || status > 2) {
            throw new JeecgBootException("状态不合法");
        }
        CoQuestionReport row = getById(id);
        if (row == null) {
            throw new JeecgBootException("记录不存在");
        }
        row.setStatus(status);
        if (remark != null) {
            row.setRemark(StringUtils.abbreviate(remark.trim(), 500));
        }
        row.setUpdateTime(new Date());
        updateById(row);
        log.info("题目纠错改状态 id={} status={}", id, status);
    }
}
