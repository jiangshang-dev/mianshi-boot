package org.jeecg.modules.mall.service;

import lombok.RequiredArgsConstructor;
import org.apache.commons.lang3.StringUtils;
import org.jeecg.modules.user.entity.FdUser;
import org.jeecg.modules.user.service.IFdUserService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Function;

@Service
@RequiredArgsConstructor
public class MallUserViewService {

    private final IFdUserService userService;

    public Map<Long, String> nicknames(Collection<Long> userIds) {
        Map<Long, String> map = new HashMap<>();
        if (userIds == null || userIds.isEmpty()) {
            return map;
        }
        Set<Long> ids = new HashSet<>();
        for (Long id : userIds) {
            if (id != null) {
                ids.add(id);
            }
        }
        if (ids.isEmpty()) {
            return map;
        }
        List<FdUser> users = userService.listByIds(ids);
        for (FdUser user : users) {
            String name = StringUtils.defaultIfBlank(user.getNickname(), user.getUsername());
            if (StringUtils.isBlank(name)) {
                name = String.valueOf(user.getId());
            }
            map.put(user.getId(), name);
        }
        return map;
    }

    public <T> void fillNickname(List<T> rows, Function<T, Long> userIdGetter, BiConsumer<T, String> nicknameSetter) {
        if (rows == null || rows.isEmpty()) {
            return;
        }
        List<Long> ids = new ArrayList<>();
        for (T row : rows) {
            ids.add(userIdGetter.apply(row));
        }
        Map<Long, String> names = nicknames(ids);
        for (T row : rows) {
            Long userId = userIdGetter.apply(row);
            String name = names.get(userId);
            if (StringUtils.isBlank(name) && userId != null) {
                name = String.valueOf(userId);
            }
            nicknameSetter.accept(row, name);
        }
    }

    public List<Long> userIdsByNickname(String nickname) {
        if (StringUtils.isBlank(nickname)) {
            return List.of();
        }
        List<FdUser> users = userService.lambdaQuery()
                .like(FdUser::getNickname, nickname.trim())
                .list();
        List<Long> ids = new ArrayList<>();
        for (FdUser user : users) {
            if (user.getId() != null) {
                ids.add(user.getId());
            }
        }
        return ids;
    }
}
