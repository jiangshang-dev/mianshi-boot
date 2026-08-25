package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.mianshi.entity.CoInterviewOption;
import org.jeecg.modules.mianshi.mapper.CoInterviewOptionMapper;
import org.jeecg.modules.mianshi.vo.AppInterviewOptionItem;
import org.jeecg.modules.mianshi.vo.AppInterviewOptionsVo;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CoInterviewOptionService extends ServiceImpl<CoInterviewOptionMapper, CoInterviewOption> {

    public static final String TYPE_ROLE = "role";
    public static final String TYPE_LEVEL = "level";
    public static final String TYPE_DIFFICULTY = "difficulty";

    public List<CoInterviewOption> listEnabled(String optionType) {
        return lambdaQuery()
                .eq(CoInterviewOption::getStatus, 1)
                .eq(StringUtils.isNotBlank(optionType), CoInterviewOption::getOptionType, optionType)
                .orderByAsc(CoInterviewOption::getOptionType)
                .orderByAsc(CoInterviewOption::getOrderNum)
                .orderByAsc(CoInterviewOption::getName)
                .list();
    }

    public AppInterviewOptionsVo listAppOptions() {
        AppInterviewOptionsVo vo = new AppInterviewOptionsVo();
        for (CoInterviewOption item : listEnabled(null)) {
            AppInterviewOptionItem row = toItem(item);
            if (TYPE_ROLE.equals(item.getOptionType())) {
                vo.getRoles().add(row);
            } else if (TYPE_LEVEL.equals(item.getOptionType())) {
                vo.getLevels().add(row);
            } else if (TYPE_DIFFICULTY.equals(item.getOptionType())) {
                vo.getDifficulties().add(row);
            }
        }
        return vo;
    }

    private static AppInterviewOptionItem toItem(CoInterviewOption item) {
        AppInterviewOptionItem row = new AppInterviewOptionItem();
        row.setName(item.getName());
        String title = item.getInterviewerTitle();
        if (StringUtils.isBlank(title) && TYPE_ROLE.equals(item.getOptionType())) {
            title = "资深" + item.getName() + "面试官";
        }
        row.setInterviewerTitle(title);
        row.setAliases(item.getAliases());
        row.setFocusModules(item.getFocusModules());
        row.setIsDefault(item.getIsDefault() == null ? 0 : item.getIsDefault());
        return row;
    }
}
