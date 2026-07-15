package com.hd.lab.business.mapper;

import com.hd.lab.business.dto.BorrowRequest;
import com.hd.lab.business.dto.MaintenanceOrderRequest;
import com.hd.lab.business.dto.ReservationRequest;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface BusinessMapper {
    @Select("""
        SELECT e.id,
               e.asset_no AS code,
               e.name,
               CASE
                 WHEN e.status IN ('maintenance', 'scrapped') THEN e.status
                 WHEN EXISTS (
                   SELECT 1
                   FROM equipment_borrow eb
                   WHERE eb.deleted = 0
                     AND eb.equipment_id = e.id
                     AND eb.status = 'approved'
                     AND eb.start_time <= NOW()
                     AND eb.end_time > NOW()
                 ) THEN 'borrowed'
                 ELSE 'available'
               END AS status,
               e.equipment_type AS equipmentType,
               e.model,
               r.name AS roomName,
               u.real_name AS owner,
               DATE_FORMAT(e.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt,
               (
                 SELECT CONCAT(eb.borrow_no, ' / ', eb.purpose, ' / ',
                   DATE_FORMAT(eb.start_time, '%Y-%m-%d %H:%i'), '-', DATE_FORMAT(eb.end_time, '%H:%i'))
                 FROM equipment_borrow eb
                 WHERE eb.deleted = 0 AND eb.equipment_id = e.id AND eb.end_time > NOW()
                 ORDER BY eb.created_at DESC
                 LIMIT 1
               ) AS latestBorrowSummary,
               (
                 SELECT eb.borrow_no
                 FROM equipment_borrow eb
                 WHERE eb.deleted = 0 AND eb.equipment_id = e.id AND eb.end_time > NOW()
                 ORDER BY eb.created_at DESC
                 LIMIT 1
               ) AS latestBorrowNo,
               (
                 SELECT eb.status
                 FROM equipment_borrow eb
                 WHERE eb.deleted = 0 AND eb.equipment_id = e.id AND eb.end_time > NOW()
                 ORDER BY eb.created_at DESC
                 LIMIT 1
               ) AS latestBorrowStatus
        FROM lab_equipment e
        LEFT JOIN lab_room r ON r.id = e.room_id
        LEFT JOIN sys_user u ON u.id = e.manager_id
        WHERE e.deleted = 0
          AND (#{keyword} IS NULL OR #{keyword} = ''
            OR e.asset_no LIKE CONCAT('%', #{keyword}, '%')
            OR e.name LIKE CONCAT('%', #{keyword}, '%')
            OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))
          AND (#{status} IS NULL OR #{status} = '' OR CASE
                 WHEN e.status IN ('maintenance', 'scrapped') THEN e.status
                 WHEN EXISTS (
                   SELECT 1
                   FROM equipment_borrow eb
                   WHERE eb.deleted = 0
                     AND eb.equipment_id = e.id
                     AND eb.status = 'approved'
                     AND eb.start_time <= NOW()
                     AND eb.end_time > NOW()
                 ) THEN 'borrowed'
                 ELSE 'available'
               END = #{status})
        ORDER BY e.updated_at DESC
        LIMIT #{size} OFFSET #{offset}
        """)
    List<Map<String, Object>> selectEquipmentPage(@Param("keyword") String keyword, @Param("status") String status,
                                                  @Param("offset") long offset, @Param("size") long size);

    @Select("""
        SELECT COUNT(1)
        FROM lab_equipment e
        LEFT JOIN sys_user u ON u.id = e.manager_id
        WHERE e.deleted = 0
          AND (#{keyword} IS NULL OR #{keyword} = ''
            OR e.asset_no LIKE CONCAT('%', #{keyword}, '%')
            OR e.name LIKE CONCAT('%', #{keyword}, '%')
            OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))
          AND (#{status} IS NULL OR #{status} = '' OR CASE
                 WHEN e.status IN ('maintenance', 'scrapped') THEN e.status
                 WHEN EXISTS (
                   SELECT 1
                   FROM equipment_borrow eb
                   WHERE eb.deleted = 0
                     AND eb.equipment_id = e.id
                     AND eb.status = 'approved'
                     AND eb.start_time <= NOW()
                     AND eb.end_time > NOW()
                 ) THEN 'borrowed'
                 ELSE 'available'
               END = #{status})
        """)
    long countEquipment(@Param("keyword") String keyword, @Param("status") String status);

    @Select("""
        SELECT e.id,
               e.room_id AS roomId,
               r.name AS roomName,
               e.asset_no AS assetNo,
               e.asset_no AS code,
               e.name,
               e.equipment_type AS equipmentType,
               e.model,
               CASE
                 WHEN e.status IN ('maintenance', 'scrapped') THEN e.status
                 WHEN EXISTS (
                   SELECT 1
                   FROM equipment_borrow eb
                   WHERE eb.deleted = 0
                     AND eb.equipment_id = e.id
                     AND eb.status = 'approved'
                     AND eb.start_time <= NOW()
                     AND eb.end_time > NOW()
                 ) THEN 'borrowed'
                 ELSE 'available'
               END AS status,
               e.purchase_date AS purchaseDate,
               e.price,
               e.high_value AS highValue,
               e.manager_id AS managerId,
               u.real_name AS owner,
               u.real_name AS manager,
               e.qr_token AS qrToken,
               e.qrcode_url AS qrcodeUrl,
               e.qr_image AS qrImage,
               e.image_file_id AS imageFileId,
               e.created_at AS createdAt,
               e.updated_at AS updatedAt
        FROM lab_equipment e
        LEFT JOIN lab_room r ON r.id = e.room_id
        LEFT JOIN sys_user u ON u.id = e.manager_id
        WHERE e.deleted = 0 AND e.id = #{id}
        """)
    Map<String, Object> selectEquipmentDetail(@Param("id") Long id);

    @Select("""
        SELECT r.id,
               r.room_code AS code,
               r.name,
               r.open_status AS status,
               r.location,
               r.capacity,
               r.risk_level AS riskLevel,
               u.real_name AS owner,
               DATE_FORMAT(r.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt,
               (
                 SELECT CONCAT(rr.reservation_no, ' / ', rr.purpose, ' / ',
                   DATE_FORMAT(rr.start_time, '%Y-%m-%d %H:%i'), '-', DATE_FORMAT(rr.end_time, '%H:%i'))
                 FROM room_reservation rr
                 WHERE rr.deleted = 0 AND rr.room_id = r.id AND rr.end_time > NOW()
                 ORDER BY rr.created_at DESC
                 LIMIT 1
               ) AS latestReservationSummary,
               (
                 SELECT rr.reservation_no
                 FROM room_reservation rr
                 WHERE rr.deleted = 0 AND rr.room_id = r.id AND rr.end_time > NOW()
                 ORDER BY rr.created_at DESC
                 LIMIT 1
               ) AS latestReservationNo,
               (
                 SELECT rr.status
                 FROM room_reservation rr
                 WHERE rr.deleted = 0 AND rr.room_id = r.id AND rr.end_time > NOW()
                 ORDER BY rr.created_at DESC
                 LIMIT 1
               ) AS latestReservationStatus
        FROM lab_room r
        LEFT JOIN sys_user u ON u.id = r.manager_id
        WHERE r.deleted = 0
          AND (#{keyword} IS NULL OR #{keyword} = ''
            OR r.room_code LIKE CONCAT('%', #{keyword}, '%')
            OR r.name LIKE CONCAT('%', #{keyword}, '%')
            OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))
          AND (#{status} IS NULL OR #{status} = '' OR r.open_status = #{status})
        ORDER BY r.updated_at DESC
        LIMIT #{size} OFFSET #{offset}
        """)
    List<Map<String, Object>> selectRoomPage(@Param("keyword") String keyword, @Param("status") String status,
                                             @Param("offset") long offset, @Param("size") long size);

    @Select("""
        SELECT COUNT(1)
        FROM lab_room r
        LEFT JOIN sys_user u ON u.id = r.manager_id
        WHERE r.deleted = 0
          AND (#{keyword} IS NULL OR #{keyword} = ''
            OR r.room_code LIKE CONCAT('%', #{keyword}, '%')
            OR r.name LIKE CONCAT('%', #{keyword}, '%')
            OR u.real_name LIKE CONCAT('%', #{keyword}, '%'))
          AND (#{status} IS NULL OR #{status} = '' OR r.open_status = #{status})
        """)
    long countRooms(@Param("keyword") String keyword, @Param("status") String status);

    @Select("""
        SELECT r.id,
               r.room_code AS roomCode,
               r.room_code AS code,
               r.name,
               r.location,
               r.capacity,
               r.risk_level AS riskLevel,
               r.manager_id AS managerId,
               u.real_name AS owner,
               r.open_status AS status,
               r.remark,
               r.created_at AS createdAt,
               r.updated_at AS updatedAt
        FROM lab_room r
        LEFT JOIN sys_user u ON u.id = r.manager_id
        WHERE r.deleted = 0 AND r.id = #{id}
        """)
    Map<String, Object> selectRoomDetail(@Param("id") Long id);

    @Select("""
        SELECT id,
               room_id AS roomId,
               station_code AS stationCode,
               status,
               remark,
               created_at AS createdAt,
               updated_at AS updatedAt
        FROM lab_station
        WHERE deleted = 0 AND room_id = #{roomId}
        ORDER BY station_code
        """)
    List<Map<String, Object>> selectStationsByRoomId(@Param("roomId") Long roomId);

    @Select("""
        SELECT id,
               room_id AS roomId,
               weekday,
               start_time AS startTime,
               end_time AS endTime,
               enabled
        FROM room_schedule
        WHERE deleted = 0 AND room_id = #{roomId}
        ORDER BY weekday, start_time
        """)
    List<Map<String, Object>> selectSchedulesByRoomId(@Param("roomId") Long roomId);

    @Select("""
        SELECT id,
               reservation_no AS reservationNo,
               room_id AS roomId,
               purpose,
               start_time AS startTime,
               end_time AS endTime,
               participant_count AS participantCount,
               status,
               approve_user_id AS approveUserId,
               approve_time AS approveTime,
               reject_reason AS rejectReason
        FROM room_reservation
        WHERE deleted = 0 AND room_id = #{roomId} AND end_time > NOW()
        ORDER BY start_time DESC
        """)
    List<Map<String, Object>> selectRoomCalendar(@Param("roomId") Long roomId);

    @Select("""
        SELECT rr.id,
               rr.reservation_no AS code,
               lr.name AS name,
               rr.status,
               su.real_name AS owner,
               rr.purpose,
               rr.start_time AS startTime,
               rr.end_time AS endTime,
               rr.participant_count AS participantCount,
               DATE_FORMAT(rr.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt
        FROM room_reservation rr
        LEFT JOIN lab_room lr ON lr.id = rr.room_id
        LEFT JOIN sys_user su ON su.id = rr.applicant_id
        WHERE rr.deleted = 0
          AND rr.status = 'pending'
          AND rr.end_time > NOW()
          AND (#{roomId} IS NULL OR rr.room_id = #{roomId})
        ORDER BY rr.created_at DESC
        """)
    List<Map<String, Object>> selectPendingReservations(@Param("roomId") Long roomId);

    @Select("""
        SELECT r.id,
               r.room_code AS code,
               r.name,
               r.open_status AS status,
               r.location,
               r.capacity,
               r.risk_level AS riskLevel,
               u.real_name AS owner,
               DATE_FORMAT(r.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt
        FROM lab_room r
        LEFT JOIN sys_user u ON u.id = r.manager_id
        WHERE r.deleted = 0 AND r.open_status = 'open'
          AND (#{startTime} IS NULL OR #{endTime} IS NULL OR NOT EXISTS (
            SELECT 1
            FROM room_reservation rr
            WHERE rr.deleted = 0
              AND rr.room_id = r.id
              AND rr.status IN ('pending', 'approved')
              AND rr.start_time < #{endTime}
              AND rr.end_time > #{startTime}
          ))
        ORDER BY r.room_code
        """)
    List<Map<String, Object>> selectAvailableRooms(@Param("startTime") LocalDateTime startTime,
                                                   @Param("endTime") LocalDateTime endTime);

    @Select("SELECT COUNT(1) FROM lab_room WHERE deleted = 0 AND id = #{id}")
    long countRoomById(@Param("id") Long id);

    @Select("SELECT COUNT(1) FROM lab_equipment WHERE deleted = 0 AND id = #{id}")
    long countEquipmentById(@Param("id") Long id);

    @Select("""
        SELECT COUNT(1)
        FROM room_reservation
        WHERE deleted = 0
          AND room_id = #{roomId}
          AND status IN ('pending', 'approved')
          AND start_time < #{endTime}
          AND end_time > #{startTime}
        """)
    long countReservationConflict(@Param("roomId") Long roomId, @Param("startTime") LocalDateTime startTime,
                                  @Param("endTime") LocalDateTime endTime);

    @Select("""
        SELECT COUNT(1)
        FROM equipment_borrow
        WHERE deleted = 0
          AND equipment_id = #{equipmentId}
          AND status IN ('pending', 'approved')
          AND start_time < #{endTime}
          AND end_time > #{startTime}
        """)
    long countBorrowConflict(@Param("equipmentId") Long equipmentId, @Param("startTime") LocalDateTime startTime,
                             @Param("endTime") LocalDateTime endTime);

    @Select("SELECT status FROM lab_equipment WHERE deleted = 0 AND id = #{id}")
    String selectEquipmentStatus(@Param("id") Long id);

    @Select("""
        SELECT e.id,
               e.id AS equipmentId,
               e.name,
               e.name AS equipmentName,
               e.asset_no AS assetNo,
               e.equipment_type AS type,
               e.equipment_type AS equipmentType,
               e.model,
               r.name AS roomName,
               CASE
                 WHEN e.status IN ('maintenance', 'scrapped') THEN e.status
                 WHEN EXISTS (
                   SELECT 1
                   FROM equipment_borrow eb
                   WHERE eb.deleted = 0
                     AND eb.equipment_id = e.id
                     AND eb.status = 'approved'
                     AND eb.start_time <= NOW()
                     AND eb.end_time > NOW()
                 ) THEN 'borrowed'
                 ELSE 'available'
               END AS status,
               u.real_name AS manager,
               u.real_name AS owner,
               e.room_id AS roomId,
               e.qrcode_url AS qrUrl,
               e.qr_image AS qrImage,
               NULL AS image,
               CONCAT('型号：', IFNULL(e.model, '未登记'), '；资产编号：', e.asset_no) AS description
        FROM lab_equipment e
        LEFT JOIN lab_room r ON r.id = e.room_id
        LEFT JOIN sys_user u ON u.id = e.manager_id
        WHERE e.deleted = 0 AND e.qr_token = #{token}
        """)
    Map<String, Object> selectEquipmentByQrToken(@Param("token") String token);

    @Select("""
        SELECT mo.id,
               mo.order_no AS orderNo,
               DATE_FORMAT(mo.created_at, '%Y-%m-%d %H:%i') AS time,
               mo.fault_desc AS faultDesc,
               mo.priority,
               mo.status,
               su.real_name AS handler,
               mo.result
        FROM maintenance_order mo
        LEFT JOIN sys_user su ON su.id = mo.handler_id
        WHERE mo.deleted = 0 AND mo.equipment_id = #{equipmentId}
        ORDER BY mo.created_at DESC
        """)
    List<Map<String, Object>> selectMaintenanceHistory(@Param("equipmentId") Long equipmentId);

    @Select("""
        SELECT eb.id,
               eb.borrow_no AS code,
               le.name AS name,
               eb.status,
               su.real_name AS owner,
               eb.purpose,
               eb.start_time AS startTime,
               eb.end_time AS endTime,
               DATE_FORMAT(eb.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt
        FROM equipment_borrow eb
        LEFT JOIN lab_equipment le ON le.id = eb.equipment_id
        LEFT JOIN sys_user su ON su.id = eb.applicant_id
        WHERE eb.deleted = 0
          AND eb.status = 'pending'
          AND eb.end_time > NOW()
          AND (#{equipmentId} IS NULL OR eb.equipment_id = #{equipmentId})
        ORDER BY eb.created_at DESC
        """)
    List<Map<String, Object>> selectPendingBorrows(@Param("equipmentId") Long equipmentId);

    @Update("""
        UPDATE room_reservation
        SET deleted = 1,
            updated_at = NOW()
        WHERE deleted = 0
          AND end_time <= NOW()
        """)
    int deleteExpiredReservations();

    @Update("""
        UPDATE equipment_borrow
        SET deleted = 1,
            updated_at = NOW()
        WHERE deleted = 0
          AND end_time <= NOW()
        """)
    int deleteExpiredBorrows();

    @Insert("""
        INSERT INTO room_reservation
        (reservation_no, room_id, applicant_id, purpose, start_time, end_time, participant_count, status,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{reservationNo}, #{request.roomId}, #{applicantId}, #{request.purpose}, #{request.startTime}, #{request.endTime},
         #{request.participantCount}, 'pending', NOW(), NOW(), #{applicantId}, #{applicantId}, 0)
        """)
    int insertReservation(@Param("reservationNo") String reservationNo, @Param("request") ReservationRequest request,
                          @Param("applicantId") Long applicantId);

    @Update("""
        UPDATE room_reservation
        SET status = #{status},
            approve_user_id = #{approveUserId},
            approve_time = NOW(),
            reject_reason = #{comment},
            updated_by = #{approveUserId},
            updated_at = NOW()
        WHERE deleted = 0 AND id = #{id} AND status = 'pending'
        """)
    int approveReservation(@Param("id") Long id, @Param("status") String status, @Param("comment") String comment,
                           @Param("approveUserId") Long approveUserId);

    @Select("""
        SELECT rr.applicant_id AS receiverId, rr.reservation_no AS applicationNo, lr.name AS applicationName
        FROM room_reservation rr
        LEFT JOIN lab_room lr ON lr.id = rr.room_id
        WHERE rr.id = #{id} AND rr.deleted = 0
        """)
    Map<String, Object> selectReservationNoticeTarget(@Param("id") Long id);

    @Insert("""
        INSERT INTO equipment_borrow
        (borrow_no, equipment_id, applicant_id, start_time, end_time, purpose, status,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{borrowNo}, #{request.equipmentId}, #{applicantId}, #{request.startTime}, #{request.endTime}, #{request.purpose},
         'pending', NOW(), NOW(), #{applicantId}, #{applicantId}, 0)
        """)
    int insertBorrow(@Param("borrowNo") String borrowNo, @Param("request") BorrowRequest request,
                     @Param("applicantId") Long applicantId);

    @Update("""
        UPDATE equipment_borrow
        SET status = #{status},
            approve_user_id = #{approveUserId},
            approve_time = NOW(),
            approve_comment = #{comment},
            updated_by = #{approveUserId},
            updated_at = NOW()
        WHERE deleted = 0 AND id = #{id} AND status = 'pending'
        """)
    int approveBorrow(@Param("id") Long id, @Param("status") String status, @Param("comment") String comment,
                      @Param("approveUserId") Long approveUserId);

    @Select("""
        SELECT eb.applicant_id AS receiverId, eb.borrow_no AS applicationNo, le.name AS applicationName
        FROM equipment_borrow eb
        LEFT JOIN lab_equipment le ON le.id = eb.equipment_id
        WHERE eb.id = #{id} AND eb.deleted = 0
        """)
    Map<String, Object> selectBorrowNoticeTarget(@Param("id") Long id);

    @Update("""
        UPDATE lab_equipment
        SET status = #{status},
            updated_by = #{operatorId},
            updated_at = NOW()
        WHERE deleted = 0 AND id = #{id}
        """)
    int updateEquipmentStatus(@Param("id") Long id, @Param("status") String status,
                              @Param("operatorId") Long operatorId);

    @Update("""
        UPDATE lab_equipment
        SET qr_token = #{token},
            qrcode_url = #{qrUrl},
            qr_image = #{qrImage},
            updated_at = NOW()
        WHERE deleted = 0 AND id = #{id}
        """)
    int updateEquipmentQrcode(@Param("id") Long id, @Param("token") String token,
                              @Param("qrUrl") String qrUrl, @Param("qrImage") String qrImage);

    @Insert("""
        INSERT INTO maintenance_order
        (order_no, equipment_id, fault_desc, priority, status, created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{orderNo}, #{request.equipmentId}, #{request.faultDesc}, #{request.priority}, 'pending',
         NOW(), NOW(), #{operatorId}, #{operatorId}, 0)
        """)
    int insertMaintenanceOrder(@Param("orderNo") String orderNo, @Param("request") MaintenanceOrderRequest request,
                               @Param("operatorId") Long operatorId);
}
