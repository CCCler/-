package com.hd.lab.duty.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface DutyMapper {
    @Select("SELECT id, name, location, status FROM duty_area WHERE deleted = 0 AND status = 'enabled' ORDER BY id")
    List<Map<String, Object>> selectAreas();

    @Select("""
        SELECT ds.id, ds.schedule_no AS scheduleNo, ds.area_id AS areaId, da.name AS areaName,
               ds.user_id AS userId, u.real_name AS userName, ds.duty_date AS dutyDate, ds.status,
               DATE_FORMAT(ds.created_at, '%Y-%m-%d %H:%i') AS createdAt
        FROM duty_schedule ds JOIN duty_area da ON da.id = ds.area_id
        JOIN sys_user u ON u.id = ds.user_id WHERE ds.deleted = 0 ORDER BY ds.duty_date DESC, ds.id DESC
        """)
    List<Map<String, Object>> selectSchedules();

    @Insert("""
        INSERT INTO duty_schedule (schedule_no, area_id, user_id, duty_date, status, created_by, updated_by)
        VALUES (#{scheduleNo}, #{areaId}, #{userId}, #{dutyDate}, 'scheduled', #{operatorId}, #{operatorId})
        """)
    int insertSchedule(@Param("scheduleNo") String scheduleNo, @Param("areaId") Long areaId, @Param("userId") Long userId,
                       @Param("dutyDate") String dutyDate, @Param("operatorId") Long operatorId);

    @Select("SELECT user_id FROM duty_schedule WHERE id = #{scheduleId} AND deleted = 0")
    Long selectScheduleUserId(@Param("scheduleId") Long scheduleId);

    @Select("SELECT status FROM duty_schedule WHERE id = #{scheduleId} AND deleted = 0")
    String selectScheduleStatus(@Param("scheduleId") Long scheduleId);

    @Select("""
        SELECT dc.id, dc.schedule_id AS scheduleId, ds.schedule_no AS scheduleNo, da.name AS areaName,
               ds.user_id AS userId,
               u.real_name AS userName, dc.photo_url AS photoUrl, dc.remark,
               DATE_FORMAT(dc.checked_in_at, '%Y-%m-%d %H:%i') AS checkedInAt
        FROM duty_checkin dc JOIN duty_schedule ds ON ds.id = dc.schedule_id
        JOIN duty_area da ON da.id = ds.area_id JOIN sys_user u ON u.id = ds.user_id
        WHERE dc.deleted = 0 ORDER BY dc.checked_in_at DESC
        """)
    List<Map<String, Object>> selectCheckins();

    @Select("""
        SELECT dc.id, dc.schedule_id AS scheduleId, ds.schedule_no AS scheduleNo, da.name AS areaName,
               ds.user_id AS userId,
               u.real_name AS userName, dc.photo_url AS photoUrl, dc.remark,
               DATE_FORMAT(dc.checked_in_at, '%Y-%m-%d %H:%i') AS checkedInAt
        FROM duty_checkin dc JOIN duty_schedule ds ON ds.id = dc.schedule_id
        JOIN duty_area da ON da.id = ds.area_id JOIN sys_user u ON u.id = ds.user_id
        WHERE dc.deleted = 0 AND ds.user_id = #{userId} ORDER BY dc.checked_in_at DESC
        """)
    List<Map<String, Object>> selectCheckinsByUserId(@Param("userId") Long userId);

    @Insert("""
        INSERT INTO duty_checkin (schedule_id, photo_url, remark, checked_in_at, created_by)
        VALUES (#{scheduleId}, #{photoUrl}, #{remark}, NOW(), #{operatorId})
        """)
    int insertCheckin(@Param("scheduleId") Long scheduleId, @Param("photoUrl") String photoUrl,
                      @Param("remark") String remark, @Param("operatorId") Long operatorId);

    @Update("UPDATE duty_schedule SET status = 'checked_in', updated_by = #{operatorId}, updated_at = NOW() WHERE id = #{scheduleId} AND status = 'scheduled'")
    int markCheckedIn(@Param("scheduleId") Long scheduleId, @Param("operatorId") Long operatorId);

    @Select("SELECT COUNT(1) FROM duty_checkin WHERE schedule_id = #{scheduleId} AND deleted = 0")
    int countCheckins(@Param("scheduleId") Long scheduleId);

    @Select("""
        SELECT hs.id, hs.schedule_id AS scheduleId, ds.schedule_no AS scheduleNo, da.name AS areaName,
               su.real_name AS dutyUserName, iu.real_name AS inspectorName, hs.score, hs.comment, hs.result,
               DATE_FORMAT(hs.scored_at, '%Y-%m-%d %H:%i') AS scoredAt
        FROM hygiene_score hs JOIN duty_schedule ds ON ds.id = hs.schedule_id JOIN duty_area da ON da.id = ds.area_id
        JOIN sys_user su ON su.id = ds.user_id JOIN sys_user iu ON iu.id = hs.inspector_id
        WHERE hs.deleted = 0 ORDER BY hs.scored_at DESC
        """)
    List<Map<String, Object>> selectScores();

    @Insert("""
        INSERT INTO hygiene_score (schedule_id, inspector_id, score, comment, result, scored_at, created_by)
        VALUES (#{scheduleId}, #{inspectorId}, #{score}, #{comment}, #{result}, NOW(), #{inspectorId})
        """)
    int insertScore(@Param("scheduleId") Long scheduleId, @Param("inspectorId") Long inspectorId,
                    @Param("score") Integer score, @Param("comment") String comment, @Param("result") String result);

    @Update("UPDATE duty_schedule SET status = #{status}, updated_by = #{operatorId}, updated_at = NOW() WHERE id = #{scheduleId}")
    int updateScheduleStatus(@Param("scheduleId") Long scheduleId, @Param("status") String status, @Param("operatorId") Long operatorId);

    @Insert("""
        INSERT INTO hygiene_rectification (task_no, schedule_id, owner_id, description, deadline, status, created_by)
        VALUES (#{taskNo}, #{scheduleId}, #{ownerId}, #{description}, DATE_ADD(CURDATE(), INTERVAL 3 DAY), 'pending', #{operatorId})
        """)
    int insertRectification(@Param("taskNo") String taskNo, @Param("scheduleId") Long scheduleId, @Param("ownerId") Long ownerId,
                            @Param("description") String description, @Param("operatorId") Long operatorId);

    @Select("""
        SELECT hr.id, hr.task_no AS taskNo, da.name AS areaName, u.real_name AS ownerName, hr.description,
               DATE_FORMAT(hr.deadline, '%Y-%m-%d') AS deadline, hr.status
        FROM hygiene_rectification hr JOIN duty_schedule ds ON ds.id = hr.schedule_id JOIN duty_area da ON da.id = ds.area_id
        JOIN sys_user u ON u.id = hr.owner_id WHERE hr.deleted = 0 ORDER BY hr.created_at DESC
        """)
    List<Map<String, Object>> selectRectifications();
}
