package com.hd.lab.business.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface RoomAvailabilityMapper {
    @Select("SELECT id FROM lab_room WHERE id=#{roomId} AND deleted=0 FOR UPDATE")
    Long lockRoom(@Param("roomId") Long roomId);

    @Select("""
        SELECT id FROM room_reservation
        WHERE room_id=#{roomId} AND deleted=0 AND status IN ('pending','approved','in_use')
          AND start_time < #{endTime} AND end_time > #{startTime}
          AND (#{excludeRoomReservationId} IS NULL OR id!=#{excludeRoomReservationId})
        ORDER BY id FOR UPDATE
        """)
    List<Long> lockRoomConflicts(@Param("roomId") Long roomId,@Param("startTime") LocalDateTime startTime,
                                 @Param("endTime") LocalDateTime endTime,
                                 @Param("excludeRoomReservationId") Long excludeRoomReservationId);

    @Select("""
        SELECT id FROM experiment_reservation
        WHERE room_id=#{roomId} AND room_reservation_id IS NULL AND deleted=0 AND status IN ('approved','in_use')
          AND start_time < #{endTime} AND end_time > #{startTime}
          AND (#{excludeTeachingReservationId} IS NULL OR id!=#{excludeTeachingReservationId})
        ORDER BY id FOR UPDATE
        """)
    List<Long> lockLegacyTeachingConflicts(@Param("roomId") Long roomId,@Param("startTime") LocalDateTime startTime,
                                           @Param("endTime") LocalDateTime endTime,
                                           @Param("excludeTeachingReservationId") Long excludeTeachingReservationId);

    @Insert("""
        INSERT INTO room_reservation(reservation_no,room_id,applicant_id,purpose,start_time,end_time,participant_count,
          status,approve_user_id,approve_time,created_at,updated_at,created_by,updated_by,deleted)
        VALUES (#{reservationNo},#{roomId},#{applicantId},#{purpose},#{startTime},#{endTime},#{participantCount},
          'approved',#{approverId},NOW(),NOW(),NOW(),#{applicantId},#{approverId},0)
        """)
    int insertApprovedTeachingOccupancy(@Param("reservationNo") String reservationNo,@Param("roomId") Long roomId,
                                        @Param("applicantId") Long applicantId,@Param("purpose") String purpose,
                                        @Param("startTime") LocalDateTime startTime,@Param("endTime") LocalDateTime endTime,
                                        @Param("participantCount") int participantCount,@Param("approverId") Long approverId);

    @Select("SELECT id FROM room_reservation WHERE reservation_no=#{reservationNo} AND deleted=0")
    Long idByNo(@Param("reservationNo") String reservationNo);

    @Select("SELECT status FROM room_reservation WHERE id=#{id} AND deleted=0 FOR UPDATE")
    String lockStatus(@Param("id") Long id);

    @Update("""
        UPDATE room_reservation SET status='cancelled',cancel_reason=#{reason},updated_at=NOW(),updated_by=#{operatorId}
        WHERE id=#{id} AND deleted=0 AND status IN ('pending','approved')
        """)
    int cancelUnused(@Param("id") Long id,@Param("reason") String reason,@Param("operatorId") Long operatorId);
}
