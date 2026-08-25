package org.jeecg.modules.mianshi.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.jeecg.modules.mianshi.vo.dashboard.CoActivityItemVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoRankItemVO;
import org.jeecg.modules.mianshi.vo.dashboard.CoTrendPointVO;

import java.util.List;

@Mapper
public interface CoDashboardMapper {

    @Select("SELECT COUNT(*) FROM co_user")
    Long countUsers();

    @Select("SELECT COUNT(*) FROM co_user WHERE create_time >= #{start} AND create_time < #{end}")
    Long countUsersBetween(@Param("start") long start, @Param("end") long end);

    @Select("SELECT COUNT(*) FROM co_user WHERE status IS NULL OR status <> 1")
    Long countDisabledUsers();

    @Select("""
            SELECT COUNT(*) FROM (
              SELECT user_id FROM co_user_study_daily WHERE study_date = CURDATE() AND user_id IS NOT NULL
              UNION
              SELECT user_id FROM co_user_checkin WHERE checkin_date = CURDATE() AND user_id IS NOT NULL
              UNION
              SELECT user_id FROM co_interview_session WHERE create_time >= #{todayStart} AND user_id IS NOT NULL
            ) t
            """)
    Long countTodayActive(@Param("todayStart") String todayStart);

    @Select("SELECT COUNT(*) FROM co_question WHERE status = 1")
    Long countEnabledQuestions();

    @Select("SELECT COUNT(*) FROM co_category WHERE status = 1")
    Long countEnabledCategories();

    @Select("SELECT IFNULL(SUM(question_count), 0) FROM co_user_study_daily WHERE study_date = CURDATE()")
    Long sumTodayQuestions();

    @Select("SELECT COUNT(DISTINCT user_id) FROM co_user_study_daily WHERE study_date = CURDATE()")
    Long countTodayLearners();

    @Select("SELECT COUNT(*) FROM co_interview_session WHERE create_time >= #{todayStart}")
    Long countTodayInterviews(@Param("todayStart") String todayStart);

    @Select("SELECT ROUND(IFNULL(AVG(score), 0)) FROM co_interview_report WHERE create_time >= #{todayStart}")
    Long avgTodayScore(@Param("todayStart") String todayStart);

    @Select("SELECT COUNT(*) FROM co_resume")
    Long countResumes();

    @Select("SELECT COUNT(*) FROM co_user_checkin WHERE checkin_date = CURDATE()")
    Long countTodayCheckins();

    @Select("SELECT COUNT(*) FROM co_user_favorite")
    Long countFavorites();

    @Select("SELECT COUNT(*) FROM co_ai_chat_session")
    Long countAiSessions();

    @Select("""
            SELECT COUNT(*) FROM co_category c
            WHERE c.status = 1
              AND NOT EXISTS (
                SELECT 1 FROM co_question q WHERE q.category_id = c.id AND q.status = 1
              )
            """)
    Long countEmptyCategories();

    @Select("""
            SELECT COUNT(*) FROM co_interview_session s
            WHERE s.ended_at IS NOT NULL
              AND NOT EXISTS (
                SELECT 1 FROM co_interview_report r WHERE r.session_id = s.id
              )
            """)
    Long countInterviewNoReport();

    @Select("""
            SELECT IFNULL(c.group_name, '技能') AS name, COUNT(q.id) AS value
            FROM co_question q
            LEFT JOIN co_category c ON c.id = q.category_id
            WHERE q.status = 1
            GROUP BY IFNULL(c.group_name, '技能')
            """)
    List<CoRankItemVO> countQuestionsByGroup();

    @Select("""
            SELECT DATE(FROM_UNIXTIME(create_time / 1000)) AS date, COUNT(*) AS count
            FROM co_user
            WHERE create_time >= #{startMillis}
            GROUP BY DATE(FROM_UNIXTIME(create_time / 1000))
            ORDER BY date
            """)
    List<CoTrendPointVO> selectUserTrend(@Param("startMillis") long startMillis);

    @Select("""
            SELECT DATE_FORMAT(study_date, '%Y-%m-%d') AS date, COUNT(DISTINCT user_id) AS count
            FROM co_user_study_daily
            WHERE study_date >= #{startDate}
            GROUP BY DATE_FORMAT(study_date, '%Y-%m-%d')
            ORDER BY date
            """)
    List<CoTrendPointVO> selectStudyTrend(@Param("startDate") String startDate);

    @Select("""
            SELECT DATE_FORMAT(create_time, '%Y-%m-%d') AS date, COUNT(*) AS count
            FROM co_interview_session
            WHERE create_time >= #{startDate}
            GROUP BY DATE_FORMAT(create_time, '%Y-%m-%d')
            ORDER BY date
            """)
    List<CoTrendPointVO> selectInterviewTrend(@Param("startDate") String startDate);

    @Select("""
            SELECT c.name AS name, IFNULL(SUM(q.view_count), 0) AS value
            FROM co_category c
            LEFT JOIN co_question q ON q.category_id = c.id AND q.status = 1
            WHERE c.status = 1
            GROUP BY c.id, c.name
            ORDER BY value DESC
            LIMIT #{limit}
            """)
    List<CoRankItemVO> selectHotCategories(@Param("limit") int limit);

    @Select("""
            SELECT topic_name AS name, COUNT(*) AS value
            FROM co_user_weak_topic
            WHERE topic_name IS NOT NULL AND topic_name <> ''
            GROUP BY topic_name
            ORDER BY value DESC
            LIMIT #{limit}
            """)
    List<CoRankItemVO> selectWeakTopics(@Param("limit") int limit);

    @Select("""
            SELECT IFNULL(NULLIF(nickname, ''), IFNULL(username, '新用户')) AS name,
                   '华为账号登录' AS `desc`,
                   create_time AS time,
                   'ant-design:user-outlined' AS avatar
            FROM co_user
            ORDER BY create_time DESC
            LIMIT #{limit}
            """)
    List<CoActivityItemVO> selectRecentUsers(@Param("limit") int limit);

    @Select("""
            SELECT IFNULL(category_name, '题库') AS name,
                   CONCAT('新增题目「', LEFT(title, 28), '」') AS `desc`,
                   UNIX_TIMESTAMP(create_time) * 1000 AS time,
                   'ant-design:file-text-outlined' AS avatar
            FROM co_question
            ORDER BY create_time DESC
            LIMIT #{limit}
            """)
    List<CoActivityItemVO> selectRecentQuestions(@Param("limit") int limit);

    @Select("""
            SELECT IFNULL(file_name, '简历') AS name,
                   '上传了简历' AS `desc`,
                   UNIX_TIMESTAMP(create_time) * 1000 AS time,
                   'ant-design:paper-clip-outlined' AS avatar
            FROM co_resume
            ORDER BY create_time DESC
            LIMIT #{limit}
            """)
    List<CoActivityItemVO> selectRecentResumes(@Param("limit") int limit);

    @Select("""
            SELECT CONCAT('综合 ', IFNULL(score, 0), ' 分') AS name,
                   '完成模拟面试' AS `desc`,
                   UNIX_TIMESTAMP(create_time) * 1000 AS time,
                   'ant-design:audio-outlined' AS avatar
            FROM co_interview_report
            ORDER BY create_time DESC
            LIMIT #{limit}
            """)
    List<CoActivityItemVO> selectRecentReports(@Param("limit") int limit);

    @Select("""
            SELECT '学习打卡' AS name,
                   CONCAT('连续 ', IFNULL(streak_count, 1), ' 天') AS `desc`,
                   UNIX_TIMESTAMP(create_time) * 1000 AS time,
                   'ant-design:check-circle-outlined' AS avatar
            FROM co_user_checkin
            ORDER BY create_time DESC
            LIMIT #{limit}
            """)
    List<CoActivityItemVO> selectRecentCheckins(@Param("limit") int limit);
}
