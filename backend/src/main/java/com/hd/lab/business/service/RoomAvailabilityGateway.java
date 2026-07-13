package com.hd.lab.business.service;

import com.hd.lab.business.mapper.RoomAvailabilityMapper;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class RoomAvailabilityGateway {
    private static final DateTimeFormatter NO_TIME=DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private final RoomAvailabilityMapper mapper;

    public RoomAvailabilityGateway(RoomAvailabilityMapper mapper){this.mapper=mapper;}

    public void assertAvailableForOrdinary(Long roomId,LocalDateTime start,LocalDateTime end) {
        lockRoom(roomId);
        assertNoConflict(roomId,start,end,null,null);
    }

    public Long createTeachingOccupancy(Long teachingReservationId,String teachingReservationNo,Long roomId,
                                        Long teacherId,LocalDateTime start,LocalDateTime end,int studentCount,
                                        Long approverId) {
        lockRoom(roomId);
        assertNoConflict(roomId,start,end,null,teachingReservationId);
        String no="RR-TEACH-"+LocalDateTime.now().format(NO_TIME)+"-"+UUID.randomUUID().toString().substring(0,6).toUpperCase();
        mapper.insertApprovedTeachingOccupancy(no,roomId,teacherId,
            "教学预约 "+teachingReservationNo,start,end,studentCount,approverId);
        return mapper.idByNo(no);
    }

    public void cancelUnusedTeachingOccupancy(Long roomReservationId,String reason,Long operatorId) {
        if(roomReservationId==null)return;
        String status=mapper.lockStatus(roomReservationId);
        if(status==null) badRequest("关联的场地预约不存在");
        if(!"pending".equals(status)&&!"approved".equals(status)) badRequest("场地预约已进入使用或结束，不能普通取消");
        if(mapper.cancelUnused(roomReservationId,reason,operatorId)!=1) badRequest("场地预约状态已变化，无法取消");
    }

    private void lockRoom(Long roomId){if(mapper.lockRoom(roomId)==null)badRequest("实验室不存在");}
    private void assertNoConflict(Long roomId,LocalDateTime start,LocalDateTime end,Long excludeRoomId,Long excludeTeachingId){
        if(!mapper.lockRoomConflicts(roomId,start,end,excludeRoomId).isEmpty()
            ||!mapper.lockLegacyTeachingConflicts(roomId,start,end,excludeTeachingId).isEmpty()) {
            badRequest("实验室时间冲突");
        }
    }
    private void badRequest(String message){throw new BusinessException(ErrorCode.BAD_REQUEST,message);}
}
