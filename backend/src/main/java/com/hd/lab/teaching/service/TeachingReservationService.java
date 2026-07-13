package com.hd.lab.teaching.service;

import com.hd.lab.business.dto.PageResult;
import com.hd.lab.business.service.RoomAvailabilityGateway;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.ReservationApproveDTO;
import com.hd.lab.teaching.dto.ReservationCreateDTO;
import com.hd.lab.teaching.dto.ReservationEquipmentDTO;
import com.hd.lab.teaching.dto.ReservationQueryDTO;
import com.hd.lab.teaching.enums.ReservationStatus;
import com.hd.lab.teaching.mapper.TeachingReservationMapper;
import com.hd.lab.teaching.vo.ReservationDetailVO;
import com.hd.lab.teaching.vo.ReservationEquipmentVO;
import com.hd.lab.teaching.vo.ReservationVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Service
public class TeachingReservationService {

    private final TeachingReservationMapper mapper;
    private final RoomAvailabilityGateway roomAvailabilityGateway;
    public TeachingReservationService(TeachingReservationMapper mapper,RoomAvailabilityGateway roomAvailabilityGateway){
        this.mapper=mapper;this.roomAvailabilityGateway=roomAvailabilityGateway;
    }

    @Transactional
    public ReservationDetailVO create(ReservationCreateDTO dto,LoginUser user) {
        if(!isTeacher(user)&&!isAdmin(user)) forbidden("仅教师或管理员可以创建教学预约");
        validateTime(dto.startTime(),dto.endTime());
        Map<String,Object> task=requireTask(dto.taskId());
        if(!isAdmin(user)&&!Objects.equals(number(task,"teacherId"),user.getUserId())) forbidden("只能预约自己负责的实验任务");
        String taskStatus=string(task,"taskStatus");
        if(!"published".equals(taskStatus)&&!"in_progress".equals(taskStatus)) badRequest("只有已发布或进行中的任务可以预约");
        Long classId=resolveClassId(number(task,"courseId"),dto.classId());
        Map<String,Object> room=requireRoom(dto.roomId());
        if(!"open".equals(string(room,"openStatus"))) badRequest("实验室当前不可开放预约");
        if(dto.studentCount()>integer(room,"capacity")) badRequest("预约人数超过实验室容量");
        validateEquipmentRequests(dto.safeEquipments());
        validateConflicts(dto.taskId(),classId,number(task,"teacherId"),dto.roomId(),dto.startTime(),dto.endTime(),null,dto.safeEquipments());
        String no="TR-"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))+"-"+
            UUID.randomUUID().toString().substring(0,8).toUpperCase();
        Long teacherId=number(task,"teacherId");
        mapper.insertReservation(no,dto.taskId(),teacherId,classId,dto.roomId(),dto.startTime(),dto.endTime(),dto.studentCount(),dto.applyReason().trim());
        Long id=mapper.idByNo(no);
        for(ReservationEquipmentDTO item:dto.safeEquipments()) mapper.insertEquipment(id,item.equipmentId(),item.quantity(),user.getUserId());
        return buildDetail(requireDetail(id));
    }

    public PageResult<ReservationVO> mine(ReservationQueryDTO query,LoginUser user) {
        validateStatus(query.status());
        if(query.startFrom()!=null&&query.startTo()!=null&&!query.startFrom().isBefore(query.startTo())) badRequest("查询开始时间必须早于结束时间");
        int page=Math.max(query.page(),1),size=Math.min(Math.max(query.size(),1),100);
        String scope=isAdmin(user)?"all":isTeacher(user)?"teacher":isStudent(user)?"student":isLabManager(user)?"manager":"none";
        long total=mapper.myCount(scope,user.getUserId(),blankToNull(query.status()),query.startFrom(),query.startTo());
        List<ReservationVO> records=mapper.myPage(scope,user.getUserId(),blankToNull(query.status()),query.startFrom(),query.startTo(),
            (long)(page-1)*size,size).stream().map(this::toVO).toList();
        return new PageResult<>(records,total,page,size);
    }

    public ReservationDetailVO detail(Long id,LoginUser user) {
        Map<String,Object> row=requireDetail(id);
        requireViewScope(row,user);
        return buildDetail(row);
    }

    public PageResult<ReservationVO> pending(int requestedPage,int requestedSize,LoginUser user) {
        if(!isAdmin(user)&&!isLabManager(user)) forbidden("仅管理员或实验室管理员可以查看待审批预约");
        int page=Math.max(requestedPage,1),size=Math.min(Math.max(requestedSize,1),100);
        boolean all=isAdmin(user);
        long total=mapper.pendingCount(all,user.getUserId());
        List<ReservationVO> records=mapper.pendingPage(all,user.getUserId(),(long)(page-1)*size,size).stream().map(this::toVO).toList();
        return new PageResult<>(records,total,page,size);
    }

    @Transactional
    public ReservationDetailVO approve(Long id,ReservationApproveDTO dto,LoginUser user) {
        Map<String,Object> snapshot=requireDetail(id);
        List<Map<String,Object>> requests=mapper.reservationEquipments(id);
        mapper.lockTeacher(number(snapshot,"teacherId"));
        mapper.lockTaskClasses(number(snapshot,"taskId"));
        Map<String,Object> room=mapper.lockRoom(number(snapshot,"roomId"));
        requireApprover(room,user);
        if(!"open".equals(string(room,"openStatus"))) badRequest("实验室当前不可开放预约");
        if(integer(snapshot,"studentCount")>integer(room,"capacity")) badRequest("预约人数超过实验室容量");
        List<Long> ids=requests.stream().map(value->number(value,"equipmentId")).sorted().toList();
        List<Map<String,Object>> locked=ids.isEmpty()?List.of():mapper.lockEquipments(ids);
        if(locked.size()!=ids.size()) badRequest("预约设备不存在");
        validateLockedEquipment(locked,requests);
        Map<String,Object> reservation=requireLocked(id);
        requirePending(reservation);
        if(!Objects.equals(number(snapshot,"taskId"),number(reservation,"taskId"))
            || !Objects.equals(number(snapshot,"roomId"),number(reservation,"roomId"))
            || !Objects.equals(dateTime(snapshot,"startTime"),dateTime(reservation,"startTime"))
            || !Objects.equals(dateTime(snapshot,"endTime"),dateTime(reservation,"endTime"))) {
            badRequest("预约资源已变化，请刷新后重试");
        }
        validateApprovalConflicts(number(reservation,"taskId"),number(reservation,"classId"),number(reservation,"teacherId"),number(reservation,"roomId"),
            dateTime(reservation,"startTime"),dateTime(reservation,"endTime"),id,toRequests(requests));
        Long roomReservationId=roomAvailabilityGateway.createTeachingOccupancy(id,string(reservation,"reservationNo"),
            number(reservation,"roomId"),number(reservation,"teacherId"),dateTime(reservation,"startTime"),
            dateTime(reservation,"endTime"),integer(reservation,"studentCount"),user.getUserId());
        if(mapper.approveAndLink(id,roomReservationId,trim(dto.comment()),user.getUserId())!=1) badRequest("预约状态已变化，无法审批");
        return buildDetail(requireDetail(id));
    }

    @Transactional
    public ReservationDetailVO reject(Long id,ReservationApproveDTO dto,LoginUser user) {
        Map<String,Object> reservation=requireLocked(id);
        requirePending(reservation);
        Map<String,Object> room=mapper.lockRoom(number(reservation,"roomId"));
        requireApprover(room,user);
        if(dto.comment()==null||dto.comment().isBlank()) badRequest("驳回原因不能为空");
        if(mapper.decide(id,ReservationStatus.REJECTED.getCode(),dto.comment().trim(),user.getUserId())!=1) badRequest("预约状态已变化，无法驳回");
        return buildDetail(requireDetail(id));
    }

    @Transactional
    public ReservationDetailVO cancel(Long id,ReservationApproveDTO dto,LoginUser user) {
        Map<String,Object> snapshot=requireDetail(id);
        mapper.lockTeacher(number(snapshot,"teacherId"));
        mapper.lockTaskClasses(number(snapshot,"taskId"));
        mapper.lockRoom(number(snapshot,"roomId"));
        Map<String,Object> reservation=requireLocked(id);
        String status=string(reservation,"status");
        if(!ReservationStatus.PENDING.getCode().equals(status)&&!ReservationStatus.APPROVED.getCode().equals(status)) badRequest("只有待审批或未使用的已批准预约允许取消");
        if(!isAdmin(user)&&(!isTeacher(user)||!Objects.equals(number(reservation,"teacherId"),user.getUserId()))) forbidden("只能取消自己的教学预约");
        if(dto.comment()==null||dto.comment().isBlank()) badRequest("取消原因不能为空");
        if(mapper.startedProcessCount(id)>0) badRequest("已有学生开始实验，不能取消预约");
        roomAvailabilityGateway.cancelUnusedTeachingOccupancy(number(reservation,"roomReservationId"),dto.comment().trim(),user.getUserId());
        if(mapper.cancel(id,dto.comment().trim(),user.getUserId())!=1) badRequest("预约状态已变化，无法取消");
        return buildDetail(requireDetail(id));
    }

    private void validateConflicts(Long taskId,Long classId,Long teacherId,Long roomId,LocalDateTime start,LocalDateTime end,
                                   Long excludeId,List<ReservationEquipmentDTO> equipments) {
        if(mapper.roomConflict(roomId,start,end,excludeId)>0) badRequest("实验室时间冲突");
        if(mapper.teacherConflict(teacherId,start,end,excludeId)>0) badRequest("教师时间冲突");
        if(mapper.classConflict(taskId,classId,start,end,excludeId)>0) badRequest("班级时间冲突");
        for(ReservationEquipmentDTO item:equipments) {
            if(mapper.usedEquipmentQuantity(item.equipmentId(),start,end,excludeId)+item.quantity()>1) badRequest("设备数量不足或时间冲突");
        }
    }

    private void validateApprovalConflicts(Long taskId,Long classId,Long teacherId,Long roomId,LocalDateTime start,LocalDateTime end,
                                           Long excludeId,List<ReservationEquipmentDTO> equipments) {
        if(!mapper.lockRoomConflicts(roomId,start,end,excludeId).isEmpty()) badRequest("实验室时间冲突");
        if(!mapper.lockTeacherConflicts(teacherId,start,end,excludeId).isEmpty()) badRequest("教师时间冲突");
        if(!mapper.lockClassConflicts(taskId,classId,start,end,excludeId).isEmpty()) badRequest("班级时间冲突");
        for(ReservationEquipmentDTO item:equipments) {
            int used=mapper.lockEquipmentUsage(item.equipmentId(),start,end,excludeId).stream().mapToInt(Integer::intValue).sum();
            if(used+item.quantity()>1) badRequest("设备数量不足或时间冲突");
        }
    }

    private void validateEquipmentRequests(List<ReservationEquipmentDTO> equipments) {
        Set<Long> ids=new HashSet<>();
        for(ReservationEquipmentDTO item:equipments) {
            if(!ids.add(item.equipmentId())) badRequest("同一设备不能重复申请");
            if(item.quantity()<1||item.quantity()>1) badRequest("设备数量不足：单个资产可用数量为1");
            Map<String,Object> equipment=mapper.equipment(item.equipmentId());
            if(equipment==null) badRequest("设备不存在: "+item.equipmentId());
            if(!"available".equals(string(equipment,"equipmentStatus"))) badRequest("设备状态不可用: "+item.equipmentId());
        }
    }

    private void validateLockedEquipment(List<Map<String,Object>> locked,List<Map<String,Object>> requests) {
        Map<Long,Map<String,Object>> byId=locked.stream().collect(java.util.stream.Collectors.toMap(value->number(value,"equipmentId"),value->value));
        for(Map<String,Object> request:requests) {
            Map<String,Object> equipment=byId.get(number(request,"equipmentId"));
            if(equipment==null||!"available".equals(string(equipment,"equipmentStatus"))) badRequest("设备状态不可用");
            if(integer(request,"quantity")!=1) badRequest("设备数量不足");
        }
    }

    private List<ReservationEquipmentDTO> toRequests(List<Map<String,Object>> values) {
        return values.stream().map(value->new ReservationEquipmentDTO(number(value,"equipmentId"),integer(value,"quantity"))).toList();
    }

    private Long resolveClassId(Long courseId,Long requestedClassId) {
        if(requestedClassId!=null) {
            if(mapper.classBelongsToCourse(courseId,requestedClassId)==0) badRequest("班级不属于任务课程或关系已失效");
            return requestedClassId;
        }
        List<Long> classIds=mapper.activeClassIds(courseId);
        if(classIds.isEmpty()) badRequest("任务课程尚未关联有效班级");
        if(classIds.size()>1) badRequest("任务课程关联多个班级，请明确选择教学班级");
        return classIds.get(0);
    }

    private void requireViewScope(Map<String,Object> row,LoginUser user) {
        if(isAdmin(user)) return;
        if(isTeacher(user)&&Objects.equals(number(row,"teacherId"),user.getUserId())) return;
        if(isLabManager(user)&&Objects.equals(number(row,"roomManagerId"),user.getUserId())) return;
        if(isStudent(user)&&mapper.studentCanView(number(row,"id"),user.getUserId())>0) return;
        forbidden("无权查看该教学预约");
    }
    private void requireApprover(Map<String,Object> room,LoginUser user) {
        if(isAdmin(user)) return;
        if(isLabManager(user)&&Objects.equals(number(room,"managerId"),user.getUserId())) return;
        forbidden("只能审批自己负责实验室的预约");
    }
    private void requirePending(Map<String,Object> row){if(!ReservationStatus.PENDING.getCode().equals(string(row,"status")))badRequest("只有待审批预约允许该操作");}
    private void validateTime(LocalDateTime start,LocalDateTime end){if(start==null||end==null||!start.isBefore(end)||!start.isAfter(LocalDateTime.now()))badRequest("预约时间必须为有效的未来时间段");}
    private void validateStatus(String status){if(status==null||status.isBlank())return;for(ReservationStatus value:ReservationStatus.values())if(value.getCode().equals(status))return;badRequest("未知预约状态: "+status);}
    private Map<String,Object> requireTask(Long id){Map<String,Object> row=mapper.task(id);if(row==null)badRequest("实验任务不存在");return row;}
    private Map<String,Object> requireRoom(Long id){Map<String,Object> row=mapper.room(id);if(row==null)badRequest("实验室不存在");return row;}
    private Map<String,Object> requireDetail(Long id){Map<String,Object> row=mapper.detail(id);if(row==null)badRequest("教学预约不存在");return row;}
    private Map<String,Object> requireLocked(Long id){Map<String,Object> row=mapper.lockReservation(id);if(row==null)badRequest("教学预约不存在");return row;}

    private ReservationVO toVO(Map<String,Object> row){return new ReservationVO(number(row,"id"),string(row,"reservationNo"),number(row,"taskId"),string(row,"taskTitle"),number(row,"teacherId"),string(row,"teacherName"),number(row,"classId"),string(row,"className"),number(row,"roomId"),string(row,"roomName"),number(row,"roomReservationId"),dateTime(row,"startTime"),dateTime(row,"endTime"),integer(row,"studentCount"),string(row,"status"),string(row,"applyReason"),dateTime(row,"createdAt"));}
    private ReservationDetailVO buildDetail(Map<String,Object> row){Long id=number(row,"id");List<ReservationEquipmentVO> equipments=mapper.equipmentDetails(id).stream().map(value->new ReservationEquipmentVO(number(value,"id"),number(value,"equipmentId"),string(value,"assetNo"),string(value,"equipmentName"),string(value,"equipmentStatus"),integer(value,"quantity"))).toList();return new ReservationDetailVO(id,string(row,"reservationNo"),number(row,"taskId"),string(row,"taskTitle"),number(row,"teacherId"),string(row,"teacherName"),number(row,"classId"),string(row,"className"),number(row,"roomId"),string(row,"roomName"),string(row,"roomLocation"),number(row,"roomReservationId"),string(row,"roomReservationStatus"),dateTime(row,"startTime"),dateTime(row,"endTime"),integer(row,"studentCount"),string(row,"status"),string(row,"applyReason"),number(row,"approveUserId"),string(row,"approveUserName"),dateTime(row,"approveTime"),string(row,"approveComment"),integer(row,"version"),dateTime(row,"createdAt"),dateTime(row,"updatedAt"),equipments);}
    private boolean isAdmin(LoginUser user){return hasRole(user,"ROLE_ADMIN")||"admin".equals(user.getUserType());}
    private boolean isTeacher(LoginUser user){return hasRole(user,"ROLE_TEACHER")||"teacher".equals(user.getUserType());}
    private boolean isStudent(LoginUser user){return hasRole(user,"ROLE_STUDENT")||"student".equals(user.getUserType());}
    private boolean isLabManager(LoginUser user){return hasRole(user,"ROLE_LAB_MANAGER")||"manager".equals(user.getUserType());}
    private boolean hasRole(LoginUser user,String role){return user.getRoles().contains(role);}
    private void badRequest(String message){throw new BusinessException(ErrorCode.BAD_REQUEST,message);}
    private void forbidden(String message){throw new BusinessException(ErrorCode.FORBIDDEN,message);}
    private String trim(String value){return value==null?null:value.trim();}
    private String blankToNull(String value){return value==null||value.isBlank()?null:value;}
    private String string(Map<String,Object> row,String key){Object value=row.get(key);return value==null?null:value.toString();}
    private Long number(Map<String,Object> row,String key){Object value=row.get(key);return value instanceof Number n?n.longValue():null;}
    private int integer(Map<String,Object> row,String key){Object value=row.get(key);return value instanceof Number n?n.intValue():0;}
    private LocalDateTime dateTime(Map<String,Object> row,String key){Object value=row.get(key);if(value instanceof LocalDateTime d)return d;if(value instanceof java.sql.Timestamp t)return t.toLocalDateTime();return null;}
}
