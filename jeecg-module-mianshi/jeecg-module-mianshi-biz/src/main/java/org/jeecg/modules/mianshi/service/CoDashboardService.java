package org.jeecg.modules.mianshi.service;

import lombok.RequiredArgsConstructor;
import org.jeecg.modules.mianshi.mapper.CoDashboardMapper;
import org.jeecg.modules.mianshi.vo.dashboard.CoActivityItemVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoDashboardOverviewVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoRankItemVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoTodoItemVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoTrendPointVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoWorkbenchVO;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
public class CoDashboardService {

    private static final ZoneId ZONE = ZoneId.of("Asia/Shanghai");
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final CoDashboardMapper mapper;

    public CoDashboardOverviewVO getOverview() {
        String todayStart = LocalDate.now(ZONE).atStartOfDay().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        long todayMillis = startOfTodayMillis();
        long tomorrowMillis = todayMillis + TimeUnit.DAYS.toMillis(1);

        CoDashboardOverviewVO vo = new CoDashboardOverviewVO();
        vo.setTotalUsers(n(mapper.countUsers()));
        vo.setTodayNewUsers(n(mapper.countUsersBetween(todayMillis, tomorrowMillis)));
        vo.setTodayActiveUsers(n(mapper.countTodayActive(todayStart)));
        vo.setEnabledQuestions(n(mapper.countEnabledQuestions()));
        vo.setEnabledCategories(n(mapper.countEnabledCategories()));
        vo.setTodayQuestionCount(n(mapper.sumTodayQuestions()));
        vo.setTodayLearners(n(mapper.countTodayLearners()));
        vo.setTodayInterviews(n(mapper.countTodayInterviews(todayStart)));
        vo.setTodayAvgScore(n(mapper.avgTodayScore(todayStart)));
        vo.setResumeCount(n(mapper.countResumes()));
        vo.setTodayCheckins(n(mapper.countTodayCheckins()));
        vo.setFavoriteCount(n(mapper.countFavorites()));
        vo.setAiSessionCount(n(mapper.countAiSessions()));
        vo.setEmptyCategoryCount(n(mapper.countEmptyCategories()));
        vo.setDisabledUserCount(n(mapper.countDisabledUsers()));
        vo.setInterviewNoReportCount(n(mapper.countInterviewNoReport()));

        vo.setSkillQuestions(0L);
        vo.setCompanyQuestions(0L);
        vo.setSpecialQuestions(0L);
        List<CoRankItemVO> groups = safeList(mapper.countQuestionsByGroup());
        for (CoRankItemVO item : groups) {
            if (item == null || item.getName() == null) {
                continue;
            }
            long value = n(item.getValue());
            if (item.getName().contains("公司")) {
                vo.setCompanyQuestions(value);
            } else if (item.getName().contains("专项")) {
                vo.setSpecialQuestions(value);
            } else {
                vo.setSkillQuestions(vo.getSkillQuestions() + value);
            }
        }
        return vo;
    }

    public CoWorkbenchVO getWorkbench() {
        CoDashboardOverviewVO overview = getOverview();
        List<CoTodoItemVO> todos = buildTodos(overview);
        long todoTotal = todos.stream().mapToLong(t -> n(t.getCount())).sum();

        List<CoActivityItemVO> activities = mergeActivities(8);
        activities.forEach(a -> a.setDate(formatRelativeTime(a.getTime())));

        CoWorkbenchVO vo = new CoWorkbenchVO();
        vo.setTodoTotal(todoTotal);
        vo.setTodayActive(overview.getTodayActiveUsers());
        vo.setTotalUsers(overview.getTotalUsers());
        vo.setTodos(todos);
        vo.setActivities(activities);
        return vo;
    }

    public List<CoTrendPointVO> getUserTrend(int days) {
        return fillDays(mapper.selectUserTrend(startMillis(days)), days);
    }

    public List<CoTrendPointVO> getStudyTrend(int days) {
        return fillDays(mapper.selectStudyTrend(startDate(days)), days);
    }

    public List<CoTrendPointVO> getInterviewTrend(int days) {
        return fillDays(mapper.selectInterviewTrend(startDate(days)), days);
    }

    public List<CoRankItemVO> getHotCategories(int limit) {
        return safeList(mapper.selectHotCategories(clamp(limit)));
    }

    public List<CoRankItemVO> getWeakTopics(int limit) {
        return safeList(mapper.selectWeakTopics(clamp(limit)));
    }

    private List<CoTodoItemVO> buildTodos(CoDashboardOverviewVO overview) {
        List<CoTodoItemVO> list = new ArrayList<>();
        addTodo(list, "空分类待补题", "启用分类下还没有题目", overview.getEmptyCategoryCount(),
                "/mianshi/category", "ant-design:folder-outlined", "#fa8c16");
        addTodo(list, "禁用账号", "已禁用、无法登录的 App 用户", overview.getDisabledUserCount(),
                "/mianshi/appUser", "ant-design:user-delete-outlined", "#f5222d");
        addTodo(list, "面试无报告", "场次已结束但还没有报告", overview.getInterviewNoReportCount(),
                "/mianshi/interviewSession", "ant-design:file-search-outlined", "#1890ff");
        list.sort(Comparator.comparing(CoTodoItemVO::getCount, Comparator.nullsLast(Comparator.reverseOrder())));
        return list;
    }

    private void addTodo(List<CoTodoItemVO> list, String title, String desc, Long count,
                         String route, String icon, String color) {
        if (count == null || count <= 0) {
            return;
        }
        CoTodoItemVO item = new CoTodoItemVO();
        item.setTitle(title);
        item.setDesc(desc);
        item.setCount(count);
        item.setRoute(route);
        item.setIcon(icon);
        item.setColor(color);
        list.add(item);
    }

    private List<CoActivityItemVO> mergeActivities(int limit) {
        List<CoActivityItemVO> all = new ArrayList<>();
        all.addAll(safeList(mapper.selectRecentUsers(5)));
        all.addAll(safeList(mapper.selectRecentQuestions(5)));
        all.addAll(safeList(mapper.selectRecentResumes(5)));
        all.addAll(safeList(mapper.selectRecentReports(5)));
        all.addAll(safeList(mapper.selectRecentCheckins(5)));
        all.sort(Comparator.comparing(CoActivityItemVO::getTime, Comparator.nullsLast(Comparator.reverseOrder())));
        if (all.size() > limit) {
            return new ArrayList<>(all.subList(0, limit));
        }
        return all;
    }

    private List<CoTrendPointVO> fillDays(List<CoTrendPointVO> raw, int days) {
        int safeDays = Math.max(1, Math.min(days, 90));
        Map<String, Long> map = new LinkedHashMap<>();
        LocalDate today = LocalDate.now(ZONE);
        for (int i = safeDays - 1; i >= 0; i--) {
            map.put(today.minusDays(i).format(DAY), 0L);
        }
        if (raw != null) {
            for (CoTrendPointVO point : raw) {
                if (point == null || point.getDate() == null) {
                    continue;
                }
                String day = point.getDate().length() >= 10 ? point.getDate().substring(0, 10) : point.getDate();
                if (map.containsKey(day)) {
                    map.put(day, n(point.getCount()));
                }
            }
        }
        List<CoTrendPointVO> result = new ArrayList<>();
        map.forEach((date, count) -> {
            CoTrendPointVO point = new CoTrendPointVO();
            point.setDate(date);
            point.setCount(count);
            result.add(point);
        });
        return result;
    }

    private String formatRelativeTime(Long time) {
        if (time == null || time <= 0) {
            return "";
        }
        LocalDateTime then = java.time.Instant.ofEpochMilli(time).atZone(ZONE).toLocalDateTime();
        long minutes = ChronoUnit.MINUTES.between(then, LocalDateTime.now(ZONE));
        if (minutes < 1) {
            return "刚刚";
        }
        if (minutes < 60) {
            return minutes + " 分钟前";
        }
        long hours = minutes / 60;
        if (hours < 24) {
            return hours + " 小时前";
        }
        return then.format(TIME);
    }

    private long startMillis(int days) {
        int safeDays = Math.max(1, Math.min(days, 90));
        return LocalDate.now(ZONE).minusDays(safeDays - 1L).atStartOfDay(ZONE).toInstant().toEpochMilli();
    }

    private String startDate(int days) {
        int safeDays = Math.max(1, Math.min(days, 90));
        return LocalDate.now(ZONE).minusDays(safeDays - 1L).format(DAY);
    }

    private long startOfTodayMillis() {
        return LocalDate.now(ZONE).atStartOfDay(ZONE).toInstant().toEpochMilli();
    }

    private long n(Long value) {
        return value == null ? 0L : value;
    }

    private int clamp(int limit) {
        return Math.max(1, Math.min(limit, 20));
    }

    private <T> List<T> safeList(List<T> list) {
        return list == null ? List.of() : list;
    }
}
