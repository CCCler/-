package com.hd.lab.teaching.service;

import com.hd.lab.business.dto.PageResult;
import com.hd.lab.business.dto.EquipmentQrReference;
import com.hd.lab.business.service.EquipmentQrResolverGateway;
import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.security.LoginUser;
import com.hd.lab.teaching.dto.AttendanceRequestDTO;
import com.hd.lab.teaching.dto.ProcessAttendanceDTO;
import com.hd.lab.teaching.dto.ProcessEquipmentDTO;
import com.hd.lab.teaching.dto.ProcessQueryDTO;
import com.hd.lab.teaching.dto.ProcessStartDTO;
import com.hd.lab.teaching.enums.ProcessStatus;
import com.hd.lab.teaching.mapper.TeachingProcessMapper;
import com.hd.lab.teaching.vo.ProcessAttendanceVO;
import com.hd.lab.teaching.vo.ProcessDetailVO;
import com.hd.lab.teaching.vo.ProcessEquipmentVO;
import com.hd.lab.teaching.vo.ProcessLogVO;
import com.hd.lab.teaching.vo.ProcessVO;
import com.hd.lab.teaching.vo.EquipmentScanContextVO;
import com.hd.lab.teaching.vo.AttendanceStatusVO;
import com.hd.lab.teaching.vo.AttendanceNoticeVO;
import com.hd.lab.teaching.vo.PanoramaEquipmentContextVO;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

@Service
public class TeachingProcessService {
    private final TeachingProcessMapper mapper;
    private final EquipmentQrResolverGateway equipmentGateway;
    private final TeachingProcessLogService logService;
    public TeachingProcessService(TeachingProcessMapper mapper,EquipmentQrResolverGateway equipmentGateway,
                                  TeachingProcessLogService logService){
        this.mapper=mapper;this.equipmentGateway=equipmentGateway;this.logService=logService;
    }

    @Transactional
    public ProcessDetailVO start(ProcessStartDTO dto,LoginUser user) {
        requireStudent(user);
        Map<String,Object> task=requireTask(dto.taskId());
        String taskStatus=string(task,"taskStatus");
        if(!"published".equals(taskStatus)&&!"in_progress".equals(taskStatus)) badRequest("任务当前不允许开始实验");
        Map<String,Object> classInfo=mapper.studentClass(dto.taskId(),user.getUserId());
        if(classInfo==null) forbidden("学生不属于该任务课程的有效班级");
        mapper.lockStudent(user.getUserId());
        if(mapper.runningCount(dto.taskId(),user.getUserId())>0) badRequest("同一学生同一任务已有进行中的实验");
        Map<String,Object> reservation=null;
        if(dto.reservationId()!=null) {
            reservation=mapper.reservation(dto.reservationId());
            validateReservation(reservation,dto.taskId(),number(classInfo,"classId"));
        } else if(mapper.activeReservationCount(dto.taskId(),number(classInfo,"classId"))>0) {
            badRequest("该任务要求有效预约，请选择预约记录");
        }
        LocalDateTime now=LocalDateTime.now();
        Long roomId=reservation==null?number(task,"taskRoomId"):number(reservation,"roomId");
        LocalDateTime start=reservation==null?now:dateTime(reservation,"startTime");
        LocalDateTime end=reservation==null?dateTime(task,"deadline"):dateTime(reservation,"endTime");
        String no="PR-"+now.format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();
        mapper.insertProcess(no,dto.taskId(),number(classInfo,"classId"),user.getUserId(),roomId,dto.reservationId(),start,end,trim(dto.remark()));
        Long id=mapper.idByNo(no);
        if(dto.reservationId()!=null) mapper.markReservationInUse(dto.reservationId(),user.getUserId());
        mapper.insertLog(id,user.getUserId(),"start",trim(dto.remark())==null?"开始实验":trim(dto.remark()));
        return buildDetail(requireDetail(id));
    }

    public PageResult<ProcessVO> mine(ProcessQueryDTO query,LoginUser user) {
        validateStatus(query.status());
        return page(null,query,user);
    }

    public ProcessDetailVO detail(Long id,LoginUser user) {
        Map<String,Object> row=requireDetail(id); requireViewScope(row,user); return buildDetail(row);
    }

    @Transactional
    public ProcessDetailVO attendance(Long id,ProcessAttendanceDTO dto,LoginUser user) {
        requireStudent(user);
        Map<String,Object> row=requireDetail(id);
        if(!Objects.equals(number(row,"studentId"),user.getUserId())) forbidden("只能为自己的实验签到");
        requireRunning(row);
        if(mapper.activeAttendanceNoticeCount(id,user.getUserId())<=0) forbidden("老师尚未发起有效签到，或签到时间已结束");
        if(mapper.attendance(id,user.getUserId())!=null) badRequest("该实验已经签到");
        boolean hasLocation=dto!=null&&dto.latitude()!=null&&dto.longitude()!=null;
        mapper.insertAttendance(id,user.getUserId(),hasLocation?"geo":"manual");
        mapper.insertLog(id,user.getUserId(),"attendance",hasLocation?locationContent(dto):"学生签到");
        attendanceNotices(user).stream()
            .filter(notice -> Objects.equals(notice.processId(), id))
            .findFirst()
            .ifPresent(notice -> mapper.markNoticeRead(notice.id(), user.getUserId()));
        return buildDetail(requireDetail(id));
    }

    @Transactional
    public ProcessDetailVO requestAttendance(Long id,LoginUser user) {
        Map<String,Object> row=requireDetail(id);
        requireOperateScope(row,user);
        requireRunning(row);
        if(mapper.attendance(id,number(row,"studentId"))!=null) badRequest("学生已经完成签到");
        LocalDateTime now=LocalDateTime.now();
        sendAttendanceNotice(row,now,now.plusMinutes(30),null,user);
        return buildDetail(requireDetail(id));
    }

    @Transactional
    public Map<String,Object> requestAttendanceBatch(AttendanceRequestDTO dto,LoginUser user) {
        if(!dto.endTime().isAfter(dto.startTime())) badRequest("签到结束时间必须晚于开始时间");
        int sent=0,skipped=0;
        for(Long taskId:dto.taskIds()) {
            Map<String,Object> task=requireTask(taskId);
            requireTeacherTaskScope(task,user);
            String taskStatus=string(task,"taskStatus");
            if(!"published".equals(taskStatus)&&!"in_progress".equals(taskStatus)) { skipped++; continue; }
            List<Map<String,Object>> students=mapper.taskStudents(taskId);
            if(students.isEmpty()) { skipped++; continue; }
            for(Map<String,Object> student:students) {
                Long studentId=number(student,"studentId");
                Long processId=mapper.runningProcessId(taskId,studentId);
                if(processId==null) {
                    processId=createAttendanceProcess(task,student,dto.startTime(),dto.endTime(),trim(dto.remark()),user);
                }
                Map<String,Object> row=requireDetail(processId);
                if(mapper.attendance(processId,studentId)!=null) { skipped++; continue; }
                if(mapper.activeAttendanceNoticeCount(processId,studentId)>0) { skipped++; continue; }
                sendAttendanceNotice(row,dto.startTime(),dto.endTime(),trim(dto.remark()),user);
                sent++;
            }
        }
        return Map.of("sent",sent,"skipped",skipped);
    }

    public List<AttendanceNoticeVO> attendanceNotices(LoginUser user) {
        requireStudent(user);
        LocalDateTime now=LocalDateTime.now();
        return mapper.attendanceNotices(user.getUserId()).stream()
            .map(row -> new AttendanceNoticeVO(number(row,"id"),number(row,"processId"),string(row,"taskTitle"),
                string(row,"content"),string(row,"actionUrl"),dateTime(row,"startTime"),dateTime(row,"endTime"),
                bool(row,"readFlag"),dateTime(row,"createdAt")))
            .filter(notice -> notice.startTime()==null || !notice.startTime().isAfter(now))
            .filter(notice -> notice.endTime()==null || !notice.endTime().isBefore(now))
            .toList();
    }

    public List<AttendanceStatusVO> attendanceStatus(Long taskId,LoginUser user) {
        Map<String,Object> task=requireTask(taskId);
        requireTeacherTaskScope(task,user);
        return mapper.attendanceStatus(taskId).stream()
            .map(row -> new AttendanceStatusVO(number(row,"taskId"),number(row,"processId"),number(row,"studentId"),
                string(row,"studentName"),number(row,"classId"),string(row,"className"),string(row,"status"),
                dateTime(row,"checkInAt"),string(row,"source"),dateTime(row,"noticeStartTime"),
                dateTime(row,"noticeEndTime"),bool(row,"noticeRead")))
            .toList();
    }

    @Transactional
    public ProcessDetailVO finish(Long id,LoginUser user) {
        Map<String,Object> row=requireDetail(id); requireOperateScope(row,user); requireRunning(row);
        if(mapper.activeEquipmentCount(id)>0) badRequest("仍有设备使用记录未结束");
        if(mapper.finish(id,user.getUserId())!=1) badRequest("实验过程状态已变化，无法结束");
        mapper.insertLog(id,user.getUserId(),"finish","完成实验");
        return buildDetail(requireDetail(id));
    }

    @Transactional
    public ProcessDetailVO startEquipment(Long id,ProcessEquipmentDTO dto,LoginUser user) {
        if(dto.quantity()!=1) badRequest("单个设备资产使用数量只能为1");
        EquipmentQrReference equipment=equipmentGateway.resolveById(dto.equipmentId());
        beginEquipmentUsage(id,equipment,dto.quantity(),trim(dto.remark()),"manual",user);
        mapper.insertLog(id,user.getUserId(),"equipment_start",logService.content(id,equipment.equipmentId(),user.getUserId(),"started","source=manual"));
        return buildDetail(requireDetail(id));
    }

    @Transactional
    public ProcessDetailVO endEquipment(Long id,ProcessEquipmentDTO dto,LoginUser user) {
        EquipmentQrReference equipment=equipmentGateway.resolveById(dto.equipmentId());
        completeEquipmentUsage(id,equipment,user);
        mapper.insertLog(id,user.getUserId(),"equipment_end",logService.content(id,equipment.equipmentId(),user.getUserId(),"completed","source=manual"));
        return buildDetail(requireDetail(id));
    }

    public EquipmentScanContextVO scanContext(Long processId,String qrToken,LoginUser user) {
        Map<String,Object> process=requireDetail(processId);requireViewScope(process,user);
        EquipmentQrReference equipment;
        try {
            equipment=equipmentGateway.resolveQrToken(qrToken);
        } catch(BusinessException exception) {
            logService.qrDenied(processId,null,user.getUserId(),exception.getMessage());
            throw exception;
        }
        try {
            validateEquipmentPolicy(process,equipment);
            Map<String,Object> usage=mapper.activeEquipmentUsage(equipment.equipmentId());
            if(usage!=null&&!Objects.equals(number(usage,"processId"),processId)) badRequest("设备正在被其他实验过程使用");
            mapper.insertLog(processId,user.getUserId(),"QR_EQUIPMENT_SCAN",logService.content(processId,equipment.equipmentId(),user.getUserId(),"allowed",null));
            return scanVO(processId,equipment,true,null,usage);
        } catch(BusinessException exception) {
            logService.qrDenied(processId,equipment.equipmentId(),user.getUserId(),exception.getMessage());
            return scanVO(processId,equipment,false,exception.getMessage(),mapper.processEquipmentUsage(processId,equipment.equipmentId(),number(process,"studentId")));
        }
    }

    @Transactional
    public EquipmentScanContextVO scanStart(Long processId,String qrToken,LoginUser user) {
        requireEquipmentOperator(requireDetail(processId),user);
        EquipmentQrReference equipment=null;
        try {
            equipment=equipmentGateway.resolveQrToken(qrToken);
            Map<String,Object> usage=beginEquipmentUsage(processId,equipment,1,"二维码扫码使用","qr",user);
            mapper.insertLog(processId,user.getUserId(),"QR_EQUIPMENT_START",logService.content(processId,equipment.equipmentId(),user.getUserId(),"started",null));
            return scanVO(processId,equipment,true,null,usage);
        } catch(BusinessException exception) {
            logService.qrDenied(processId,equipment==null?null:equipment.equipmentId(),user.getUserId(),exception.getMessage());
            throw exception;
        }
    }

    @Transactional
    public EquipmentScanContextVO scanEnd(Long processId,String qrToken,LoginUser user) {
        requireEquipmentOperator(requireDetail(processId),user);
        EquipmentQrReference equipment=null;
        try {
            equipment=equipmentGateway.resolveQrToken(qrToken);
            Map<String,Object> usage=completeEquipmentUsage(processId,equipment,user);
            mapper.insertLog(processId,user.getUserId(),"QR_EQUIPMENT_END",logService.content(processId,equipment.equipmentId(),user.getUserId(),"completed",null));
            return scanVO(processId,equipment,true,null,usage);
        } catch(BusinessException exception) {
            logService.qrDenied(processId,equipment==null?null:equipment.equipmentId(),user.getUserId(),exception.getMessage());
            throw exception;
        }
    }

    public PanoramaEquipmentContextVO panoramaContext(Long processId,Long equipmentId,Long sceneId,LoginUser user) {
        Map<String,Object> process=requireDetail(processId);requireViewScope(process,user);
        EquipmentQrReference equipment=equipmentGateway.resolveById(equipmentId);
        try {
            validatePanoramaScene(process,sceneId);
            validateEquipmentPolicy(process,equipment);
            Map<String,Object> active=mapper.activeEquipmentUsage(equipmentId);
            if(active!=null&&!Objects.equals(number(active,"processId"),processId)) badRequest("设备正在被其他实验过程使用");
            Map<String,Object> own=mapper.processEquipmentUsage(processId,equipmentId,number(process,"studentId"));
            if(active==null&&own!=null&&"completed".equals(string(own,"status"))) badRequest("该过程中的设备使用已经结束，不能重复创建记录");
            Map<String,Object> usage=active!=null?active:own;
            mapper.insertLog(processId,user.getUserId(),"PANORAMA_EQUIPMENT_CONTEXT",logService.content(processId,equipmentId,user.getUserId(),"allowed",null));
            return panoramaVO(process,equipment,true,null,usage,active==null&&own==null,active!=null);
        } catch(BusinessException exception) {
            logService.panoramaDenied(processId,equipmentId,user.getUserId(),exception.getMessage());
            Map<String,Object> usage=mapper.processEquipmentUsage(processId,equipmentId,number(process,"studentId"));
            return panoramaVO(process,equipment,false,exception.getMessage(),usage,false,false);
        }
    }

    @Transactional
    public PanoramaEquipmentContextVO panoramaStart(Long processId,Long equipmentId,Long sceneId,LoginUser user) {
        EquipmentQrReference equipment=equipmentGateway.resolveById(equipmentId);
        try {
            Map<String,Object> process=requireDetail(processId);requireEquipmentOperator(process,user);validatePanoramaScene(process,sceneId);
            Map<String,Object> usage=beginEquipmentUsage(processId,equipment,1,"3D全景热点使用","panorama",user);
            mapper.insertLog(processId,user.getUserId(),"PANORAMA_EQUIPMENT_START",logService.content(processId,equipmentId,user.getUserId(),"started",null));
            return panoramaVO(requireDetail(processId),equipment,true,null,usage,false,true);
        } catch(BusinessException exception) {
            logService.panoramaDenied(processId,equipmentId,user.getUserId(),exception.getMessage());
            throw exception;
        }
    }

    @Transactional
    public PanoramaEquipmentContextVO panoramaEnd(Long processId,Long equipmentId,Long sceneId,LoginUser user) {
        EquipmentQrReference equipment=equipmentGateway.resolveById(equipmentId);
        try {
            Map<String,Object> process=requireDetail(processId);requireEquipmentOperator(process,user);validatePanoramaScene(process,sceneId);
            if(!Objects.equals(number(process,"roomId"),equipment.roomId())) badRequest("设备不属于当前实验过程所在实验室");
            Map<String,Object> usage=completeEquipmentUsage(processId,equipment,user);
            mapper.insertLog(processId,user.getUserId(),"PANORAMA_EQUIPMENT_END",logService.content(processId,equipmentId,user.getUserId(),"completed",null));
            return panoramaVO(requireDetail(processId),equipment,true,null,usage,false,false);
        } catch(BusinessException exception) {
            logService.panoramaDenied(processId,equipmentId,user.getUserId(),exception.getMessage());
            throw exception;
        }
    }

    private void validatePanoramaScene(Map<String,Object> process,Long sceneId) {
        Long sceneRoomId=mapper.panoramaSceneRoom(sceneId);
        if(sceneRoomId==null) badRequest("全景场景不存在或未启用");
        if(!Objects.equals(number(process,"roomId"),sceneRoomId)) badRequest("当前实验过程不属于该实验室，无法操作设备。");
    }

    private PanoramaEquipmentContextVO panoramaVO(Map<String,Object> process,EquipmentQrReference equipment,boolean allowed,
                                                    String reason,Map<String,Object> usage,boolean canStart,boolean canEnd) {
        return new PanoramaEquipmentContextVO(number(process,"id"),equipment.equipmentId(),equipment.assetNo(),equipment.equipmentName(),
            equipment.equipmentType(),equipment.equipmentStatus(),equipment.roomId(),number(process,"roomId"),allowed,reason,
            usage==null?null:number(usage,"id"),usage==null?null:string(usage,"status"),usage==null?null:string(usage,"usageSource"),
            canStart,canEnd);
    }

    private Map<String,Object> beginEquipmentUsage(Long processId,EquipmentQrReference requested,int quantity,
                                                    String remark,String source,LoginUser user) {
        if(mapper.lockProcess(processId)==null) badRequest("实验过程不存在");
        Map<String,Object> process=requireDetail(processId);requireEquipmentOperator(process,user);requireRunning(process);
        EquipmentQrReference equipment=equipmentGateway.lockById(requested.equipmentId());
        validateEquipmentPolicy(process,equipment);
        Long usageUserId=number(process,"studentId");
        Map<String,Object> active=mapper.activeEquipmentUsage(equipment.equipmentId());
        if(active!=null) {
            if(Objects.equals(number(active,"processId"),processId)&&Objects.equals(number(active,"userId"),usageUserId)) return active;
            badRequest("设备正在被其他实验过程使用");
        }
        Map<String,Object> existing=mapper.processEquipmentUsage(processId,equipment.equipmentId(),usageUserId);
        if(existing!=null) badRequest("该过程中的设备使用已经结束，不能重复创建记录");
        mapper.startEquipment(processId,equipment.equipmentId(),usageUserId,quantity,remark,source,user.getUserId());
        return mapper.processEquipmentUsage(processId,equipment.equipmentId(),usageUserId);
    }

    private Map<String,Object> completeEquipmentUsage(Long processId,EquipmentQrReference requested,LoginUser user) {
        if(mapper.lockProcess(processId)==null) badRequest("实验过程不存在");
        Map<String,Object> process=requireDetail(processId);requireEquipmentOperator(process,user);requireRunning(process);
        EquipmentQrReference equipment=equipmentGateway.lockById(requested.equipmentId());
        Long usageUserId=number(process,"studentId");
        Map<String,Object> usage=mapper.processEquipmentUsage(processId,equipment.equipmentId(),usageUserId);
        if(usage==null) badRequest("没有可结束的当前学生设备使用记录");
        if("completed".equals(string(usage,"status"))) return usage;
        if(!"in_use".equals(string(usage,"status"))) badRequest("设备使用记录状态不允许结束");
        if(mapper.endEquipment(number(usage,"id"),user.getUserId())!=1) badRequest("设备使用记录已被其他操作结束");
        return mapper.processEquipmentUsage(processId,equipment.equipmentId(),usageUserId);
    }

    private void validateEquipmentPolicy(Map<String,Object> process,EquipmentQrReference equipment) {
        if(!"available".equals(equipment.equipmentStatus())) badRequest("设备状态不可用: "+equipment.equipmentStatus());
        if(!Objects.equals(number(process,"roomId"),equipment.roomId())) badRequest("设备不属于当前实验过程所在实验室");
        Long reservationId=number(process,"reservationId");
        if(reservationId==null) badRequest("实验过程未关联有效教学预约");
        Map<String,Object> reservation=mapper.reservation(reservationId);
        if(reservation==null) badRequest("教学预约不存在");
        String teachingStatus=string(reservation,"status");
        if(!"approved".equals(teachingStatus)&&!"in_use".equals(teachingStatus)) badRequest("教学预约状态无效");
        if(number(reservation,"roomReservationId")!=null) {
            String roomStatus=string(reservation,"roomReservationStatus");
            if(!"approved".equals(roomStatus)&&!"in_use".equals(roomStatus)) badRequest("关联场地预约未批准或已失效");
        }
        LocalDateTime now=LocalDateTime.now();
        if(now.isBefore(dateTime(reservation,"startTime"))||!now.isBefore(dateTime(reservation,"endTime"))) badRequest("当前不在教学预约时间窗口");
        int allocated=mapper.reservationEquipmentCount(reservationId);
        if(allocated>0&&mapper.reservationHasEquipment(reservationId,equipment.equipmentId())==0) badRequest("设备不在当前教学预约的分配范围内");
    }

    private EquipmentScanContextVO scanVO(Long processId,EquipmentQrReference equipment,boolean allowed,String reason,Map<String,Object> usage) {
        return new EquipmentScanContextVO(processId,equipment.equipmentId(),equipment.assetNo(),equipment.equipmentName(),
            equipment.equipmentType(),equipment.equipmentStatus(),equipment.roomId(),equipment.roomName(),allowed,reason,
            usage==null?null:number(usage,"id"),usage==null?null:string(usage,"status"));
    }

    public PageResult<ProcessVO> taskProcesses(Long taskId,ProcessQueryDTO query,LoginUser user) {
        Map<String,Object> task=requireTask(taskId);
        if(!isAdmin(user)&&!isTeacher(user)&&!isLabManager(user)&&!isStudent(user)) forbidden("无权查看实验过程");
        if(isTeacher(user)&&!Objects.equals(number(task,"teacherId"),user.getUserId())) forbidden("只能查看自己任务的实验过程");
        validateStatus(query.status());
        return page(taskId,query,user);
    }

    private PageResult<ProcessVO> page(Long taskId,ProcessQueryDTO query,LoginUser user) {
        int page=Math.max(query.page(),1),size=Math.min(Math.max(query.size(),1),100);
        String scope=isAdmin(user)?"all":isStudent(user)?"student":isTeacher(user)?"teacher":isLabManager(user)?"manager":"none";
        String status=blankToNull(query.status());
        long total=mapper.countPage(scope,user.getUserId(),taskId,status);
        List<ProcessVO> records=mapper.page(scope,user.getUserId(),taskId,status,(long)(page-1)*size,size).stream().map(this::toVO).toList();
        return new PageResult<>(records,total,page,size);
    }

    private void validateReservation(Map<String,Object> reservation,Long taskId,Long classId) {
        if(reservation==null||!Objects.equals(number(reservation,"taskId"),taskId)) badRequest("预约不存在或不属于当前任务");
        if(number(reservation,"classId")!=null&&!Objects.equals(number(reservation,"classId"),classId)) badRequest("预约不属于学生所在班级");
        String status=string(reservation,"status");
        if(!"approved".equals(status)&&!"in_use".equals(status)) badRequest("预约状态无效");
        if(number(reservation,"roomReservationId")!=null&&!"approved".equals(string(reservation,"roomReservationStatus"))) badRequest("关联场地预约未批准或已失效");
        LocalDateTime now=LocalDateTime.now();
        if(now.isBefore(dateTime(reservation,"startTime"))||now.isAfter(dateTime(reservation,"endTime"))) badRequest("当前不在预约时间窗口");
    }

    private void requireViewScope(Map<String,Object> row,LoginUser user) {
        if(isAdmin(user))return;
        if(isStudent(user)&&Objects.equals(number(row,"studentId"),user.getUserId()))return;
        if(isTeacher(user)&&Objects.equals(number(row,"teacherId"),user.getUserId()))return;
        if(isLabManager(user)&&Objects.equals(number(row,"roomManagerId"),user.getUserId()))return;
        forbidden("无权查看该实验过程");
    }
    private void requireOperateScope(Map<String,Object> row,LoginUser user) {
        if(isAdmin(user))return;
        if(isStudent(user)&&Objects.equals(number(row,"studentId"),user.getUserId()))return;
        if(isTeacher(user)&&Objects.equals(number(row,"teacherId"),user.getUserId()))return;
        if(isLabManager(user)&&Objects.equals(number(row,"roomManagerId"),user.getUserId()))return;
        forbidden("无权操作该实验过程");
    }
    private void requireEquipmentOperator(Map<String,Object> row,LoginUser user) {
        if(isStudent(user)) {
            if(Objects.equals(number(row,"studentId"),user.getUserId()))return;
            forbidden("只能操作自己的实验过程设备");
        }
        if(isLabManager(user)) forbidden("实验室管理员默认不能代替学生操作设备使用");
        if(!user.getPermissions().contains("teaching:process:manage")) forbidden("代操作需要实验过程管理权限");
        if(isAdmin(user))return;
        if(isTeacher(user)&&Objects.equals(number(row,"teacherId"),user.getUserId()))return;
        forbidden("只能代操作自己任务下的学生实验过程");
    }
    private void requireRunning(Map<String,Object> row){if(!ProcessStatus.RUNNING.getCode().equals(string(row,"status")))badRequest("只有进行中的实验允许该操作");}
    private void sendAttendanceNotice(Map<String,Object> row,LocalDateTime startTime,LocalDateTime endTime,String remark,LoginUser user){
        Long processId=number(row,"id"),studentId=number(row,"studentId");
        String taskTitle=string(row,"taskTitle");
        String content="请在 "+startTime.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"))+" 至 "
            +endTime.format(DateTimeFormatter.ofPattern("HH:mm"))+" 完成《"+taskTitle+"》定位签到";
        if(remark!=null&&!remark.isBlank()) content=content+"；说明："+remark;
        mapper.insertAttendanceNotice(studentId,processId,"实验定位签到通知",content,"/teaching/process/"+processId,startTime,endTime);
        mapper.insertLog(processId,user.getUserId(),"attendance_request",content);
    }
    private Long createAttendanceProcess(Map<String,Object> task,Map<String,Object> student,LocalDateTime startTime,LocalDateTime endTime,String remark,LoginUser user){
        String no="PR-"+LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"))+"-"+UUID.randomUUID().toString().substring(0,8).toUpperCase();
        mapper.insertProcess(no,number(task,"taskId"),number(student,"classId"),number(student,"studentId"),number(task,"taskRoomId"),null,
            startTime,endTime,remark==null?"教师发起签到自动创建":remark);
        Long processId=mapper.idByNo(no);
        mapper.insertLog(processId,user.getUserId(),"start","教师发起签到自动创建实验过程");
        return processId;
    }
    private void requireTeacherTaskScope(Map<String,Object> task,LoginUser user){
        if(isAdmin(user)) return;
        if(isTeacher(user)&&Objects.equals(number(task,"teacherId"),user.getUserId())) return;
        forbidden("只能为自己负责的实验任务发起签到");
    }
    private String locationContent(ProcessAttendanceDTO dto){
        StringBuilder builder=new StringBuilder("学生定位签到");
        builder.append("，经纬度=").append(dto.latitude()).append(",").append(dto.longitude());
        if(dto.accuracy()!=null) builder.append("，精度约").append(dto.accuracy()).append("米");
        if(dto.address()!=null&&!dto.address().isBlank()) builder.append("，位置=").append(dto.address().trim());
        return builder.toString();
    }
    private void requireStudent(LoginUser user){if(!isStudent(user))forbidden("仅学生可以开始个人实验或签到");}
    private void validateStatus(String status){if(status==null||status.isBlank())return;for(ProcessStatus value:ProcessStatus.values())if(value.getCode().equals(status))return;badRequest("未知过程状态: "+status);}
    private Map<String,Object> requireTask(Long id){Map<String,Object> row=mapper.task(id);if(row==null)badRequest("实验任务不存在");return row;}
    private Map<String,Object> requireDetail(Long id){Map<String,Object> row=mapper.detail(id);if(row==null)badRequest("实验过程不存在");return row;}

    private ProcessDetailVO buildDetail(Map<String,Object> row){Long id=number(row,"id"),studentId=number(row,"studentId");Map<String,Object> attendance=studentId==null?null:mapper.attendance(id,studentId);ProcessAttendanceVO attendanceVO=attendance==null?null:new ProcessAttendanceVO(number(attendance,"id"),number(attendance,"studentId"),string(attendance,"studentName"),string(attendance,"status"),dateTime(attendance,"checkInAt"),dateTime(attendance,"checkOutAt"),string(attendance,"source"));List<ProcessEquipmentVO> equipments=mapper.equipments(id).stream().map(value->new ProcessEquipmentVO(number(value,"id"),number(value,"equipmentId"),string(value,"assetNo"),string(value,"equipmentName"),number(value,"userId"),string(value,"userName"),integer(value,"quantity"),string(value,"status"),dateTime(value,"startTime"),dateTime(value,"endTime"),string(value,"remark"))).toList();List<ProcessLogVO> logs=mapper.logs(id).stream().map(value->new ProcessLogVO(number(value,"id"),number(value,"processId"),number(value,"operatorId"),string(value,"operatorName"),string(value,"actionType"),string(value,"content"),dateTime(value,"createdAt"))).toList();return new ProcessDetailVO(id,string(row,"processNo"),number(row,"taskId"),string(row,"taskTitle"),studentId,string(row,"studentName"),number(row,"classId"),string(row,"className"),number(row,"roomId"),string(row,"roomName"),number(row,"roomManagerId"),number(row,"reservationId"),string(row,"status"),dateTime(row,"startTime"),dateTime(row,"endTime"),dateTime(row,"actualStartTime"),dateTime(row,"actualEndTime"),string(row,"remark"),integer(row,"version"),attendanceVO,equipments,logs);}
    private ProcessVO toVO(Map<String,Object> row){return new ProcessVO(number(row,"id"),string(row,"processNo"),number(row,"taskId"),string(row,"taskTitle"),number(row,"studentId"),string(row,"studentName"),number(row,"classId"),string(row,"className"),number(row,"roomId"),string(row,"roomName"),number(row,"reservationId"),string(row,"status"),dateTime(row,"actualStartTime"),dateTime(row,"actualEndTime"));}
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
    private boolean bool(Map<String,Object> row,String key){Object value=row.get(key);return value instanceof Boolean b?b:value instanceof Number n&&n.intValue()!=0;}
    private LocalDateTime dateTime(Map<String,Object> row,String key){Object value=row.get(key);if(value instanceof LocalDateTime d)return d;if(value instanceof java.sql.Timestamp t)return t.toLocalDateTime();return null;}
}
