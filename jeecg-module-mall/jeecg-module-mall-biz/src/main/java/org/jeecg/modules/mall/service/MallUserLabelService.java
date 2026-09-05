//package org.jeecg.modules.mall.service;
//
//import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
//import lombok.RequiredArgsConstructor;
//import org.apache.commons.lang3.StringUtils;
//import org.jeecg.modules.mall.entity.MallHasNickname;
//import org.jeecg.modules.user.entity.FdUser;
//import org.jeecg.modules.user.service.IFdUserService;
//import org.springframework.stereotype.Service;
//
//import java.util.Collection;
//import java.util.HashMap;
//import java.util.List;
//import java.util.Map;
//import java.util.stream.Collectors;
//
//@Service
//@RequiredArgsConstructor
//public class MallUserLabelService {
//
//    private final IFdUserService userService;
//
//    public Map<String, String[]> withoutNickname(Map<String, String[]> params) {
//        Map<String, String[]> map = new HashMap<>(params);
//        map.remove("nickname");
//        return map;
//    }
//
//    public <T> void applyNicknameFilter(QueryWrapper<T> qw, String keyword) {
//        if (StringUtils.isBlank(keyword)) {
//            return;
//        }
//        List<Long> ids = findIds(keyword.trim());
//        if (ids.isEmpty()) {
//            qw.apply("1 = 0");
//            return;
//        }
//        qw.in("user_id", ids);
//    }
//
//    public void fillNicknames(List<? extends MallHasNickname> records) {
//        if (records == null || records.isEmpty()) {
//            return;
//        }
//        List<Long> ids = records.stream()
//                .map(MallHasNickname::getUserId)
//                .filter(id -> id != null)
//                .distinct()
//                .collect(Collectors.toList());
//        Map<Long, String> names = mapNicknames(ids);
//        for (MallHasNickname record : records) {
//            if (record.getUserId() == null) {
//                continue;
//            }
//            String name = names.get(record.getUserId());
//            record.setNickname(StringUtils.defaultIfBlank(name, String.valueOf(record.getUserId())));
//        }
//    }
//
//    private Map<Long, String> mapNicknames(Collection<Long> userIds) {
//        Map<Long, String> map = new HashMap<>();
//        if (userIds == null || userIds.isEmpty()) {
//            return map;
//        }
//        List<FdUser> users = userService.listByIds(userIds);
//        for (FdUser user : users) {
//            if (user.getId() == null) {
//                continue;
//            }
//            String name = StringUtils.defaultIfBlank(user.getNickname(), user.getUsername());
//            map.put(user.getId(), StringUtils.defaultIfBlank(name, String.valueOf(user.getId())));
//        }
//        return map;
//    }
//
//    private List<Long> findIds(String keyword) {
//        List<FdUser> users = userService.lambdaQuery()
//                .and(w -> {
//                    w.like(FdUser::getNickname, keyword).or().like(FdUser::getUsername, keyword);
//                    if (keyword.chars().allMatch(Character::isDigit)) {
//                        try {
//                            w.or().eq(FdUser::getId, Long.parseLong(keyword));
//                        } catch (NumberFormatException ignored) {
//                        }
//                    }
//                })
//                .list();
//        return users.stream().map(FdUser::getId).filter(id -> id != null).distinct().collect(Collectors.toList());
//    }
//}
