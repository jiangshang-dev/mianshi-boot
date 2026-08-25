package org.jeecg.modules.mianshi.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.common.system.query.QueryGenerator;
import org.jeecg.modules.mianshi.entity.CoAppUser;
import org.jeecg.modules.mianshi.entity.CoHasUsername;
import org.springframework.stereotype.Service;

import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CoUserLookupService {

    private final CoAppUserService appUserService;

    public <T extends CoHasUsername> IPage<T> queryPage(T query,
                                                        Integer pageNo,
                                                        Integer pageSize,
                                                        HttpServletRequest req,
                                                        IService<T> svc) {
        String username = query.getUsername();
        QueryWrapper<T> qw = QueryGenerator.initQueryWrapper(query, req.getParameterMap());
        applyUsernameFilter(qw, username);
        IPage<T> page = svc.page(new Page<>(pageNo, pageSize), qw);
        fillUsernames(page.getRecords());
        return page;
    }

    public <T> void applyUsernameFilter(QueryWrapper<T> qw, String keyword) {
        if (StringUtils.isBlank(keyword)) {
            return;
        }
        List<String> ids = findIds(keyword.trim());
        if (ids.isEmpty()) {
            qw.apply("1 = 0");
            return;
        }
        qw.in("user_id", ids);
    }

    public void fillUsernames(List<? extends CoHasUsername> records) {
        if (records == null || records.isEmpty()) {
            return;
        }
        List<String> ids = records.stream()
                .map(CoHasUsername::getUserId)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
        Map<String, String> names = mapUsernames(ids);
        for (CoHasUsername record : records) {
            String name = names.get(record.getUserId());
            if (StringUtils.isBlank(name)) {
                name = record.getUserId();
            }
            record.setUsername(name);
        }
    }

    public Map<String, String> mapUsernames(Collection<String> userIds) {
        Map<String, String> map = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return map;
        }
        List<CoAppUser> users = appUserService.listByIds(userIds);
        for (CoAppUser user : users) {
            if (user.getId() == null) {
                continue;
            }
            String name = StringUtils.defaultIfBlank(user.getUsername(), user.getNickname());
            map.put(String.valueOf(user.getId()), name);
        }
        return map;
    }

    private List<String> findIds(String keyword) {
        QueryWrapper<CoAppUser> qw = new QueryWrapper<>();
        qw.and(w -> {
            w.like("username", keyword).or().like("nickname", keyword);
            if (keyword.chars().allMatch(Character::isDigit)) {
                w.or().eq("id", keyword);
            }
        });
        return appUserService.list(qw).stream()
                .map(CoAppUser::getId)
                .filter(StringUtils::isNotBlank)
                .distinct()
                .collect(Collectors.toList());
    }
}
