package com.hd.lab.workbench.mapper;

import com.hd.lab.workbench.vo.WorkbenchNoticeVO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface WorkbenchNoticeMapper {

    @Select("""
        SELECT CONCAT('REPORT_MISSING:',t.id,':',#{userId}) AS `key`, 'teaching' category,
          'REPORT_MISSING' type, 'warning' level, '实验报告待提交' title,
          CONCAT('《',t.title,'》将在',DATE_FORMAT(t.deadline,'%m月%d日 %H:%i'),'截止') content,
          'experiment_task' sourceType,t.id sourceId,COALESCE(t.published_at,t.updated_at) occurredAt,t.deadline dueAt,
          CONCAT('/teaching/tasks/',t.id) route,'去提交' actionLabel,'teaching:submission:submit' requiredPermission,
          0 overdue,1 actionRequired
        FROM experiment_task t
        WHERE t.deleted=0 AND t.status IN ('published','in_progress') AND t.deadline>=NOW()
          AND EXISTS (
            SELECT 1 FROM course_class cc JOIN student_class sc ON sc.class_id=cc.class_id
             AND sc.status='active' AND sc.deleted=0
            WHERE cc.course_id=t.course_id AND cc.status='active' AND cc.deleted=0 AND sc.student_id=#{userId}
          )
          AND NOT EXISTS (SELECT 1 FROM experiment_submission s WHERE s.task_id=t.id AND s.student_id=#{userId} AND s.deleted=0)
        UNION ALL
        SELECT CONCAT('REPORT_RETURNED:',s.id,':',#{userId}), 'teaching','REPORT_RETURNED','warning',
          '实验报告需要修改',CONCAT('《',t.title,'》已退回：',COALESCE(s.return_comment,'请根据教师意见修改后重新提交')),
          'experiment_submission',s.id,s.returned_at,t.deadline,'/teaching/submissions','重新提交',
          'teaching:submission:submit',IF(t.deadline<NOW(),1,0),1
        FROM experiment_submission s JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0
        WHERE s.deleted=0 AND s.student_id=#{userId} AND s.status='returned'
        UNION ALL
        SELECT CONCAT('TEACHING_RESERVATION_RESULT:',r.id,':',#{userId}), 'reservation','TEACHING_RESERVATION_RESULT',
          IF(r.status='approved','info','warning'),
          CASE r.status WHEN 'approved' THEN '实验预约已通过' WHEN 'rejected' THEN '实验预约已驳回' ELSE '实验预约已取消' END,
          CONCAT(room.name,' · ',DATE_FORMAT(r.start_time,'%m月%d日 %H:%i')),
          'experiment_reservation',r.id,r.updated_at,r.start_time,CONCAT('/teaching/tasks/',r.task_id),'查看预约',
          'teaching:reservation:view',0,0
        FROM experiment_reservation r
        JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        JOIN experiment_task t ON t.id=r.task_id AND t.deleted=0
        WHERE r.deleted=0 AND r.status IN ('approved','rejected','cancelled')
          AND r.updated_at>=DATE_SUB(NOW(),INTERVAL 7 DAY)
          AND EXISTS (
            SELECT 1 FROM course_class cc JOIN student_class sc ON sc.class_id=cc.class_id
             AND sc.status='active' AND sc.deleted=0
            WHERE cc.course_id=t.course_id AND cc.status='active' AND cc.deleted=0 AND sc.student_id=#{userId}
              AND (r.class_id IS NULL OR r.class_id=sc.class_id)
          )
        UNION ALL
        SELECT CONCAT('ROOM_RESERVATION_RESULT:',r.id,':',#{userId}), 'reservation','ROOM_RESERVATION_RESULT',
          IF(r.status='approved','info','warning'),
          CASE r.status WHEN 'approved' THEN '场地预约已通过' WHEN 'rejected' THEN '场地预约已驳回' ELSE '场地预约已取消' END,
          CONCAT(room.name,' · ',DATE_FORMAT(r.start_time,'%m月%d日 %H:%i')),
          'room_reservation',r.id,r.updated_at,r.start_time,'/rooms','查看预约','room:view',0,0
        FROM room_reservation r JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        WHERE r.deleted=0 AND r.applicant_id=#{userId} AND r.status IN ('approved','rejected','cancelled')
          AND r.updated_at>=DATE_SUB(NOW(),INTERVAL 7 DAY)
          AND NOT EXISTS (SELECT 1 FROM experiment_reservation er WHERE er.room_reservation_id=r.id AND er.deleted=0)
        UNION ALL
        SELECT CONCAT('BORROW_RESULT:',b.id,':',#{userId}), 'equipment','BORROW_RESULT',
          IF(b.status='approved','info','warning'),
          IF(b.status='approved','设备借用已批准','设备借用已驳回'),
          CONCAT(e.name,' · ',e.asset_no),'equipment_borrow',b.id,b.updated_at,b.end_time,'/equipment','查看借用',
          'equipment:view',0,0
        FROM equipment_borrow b JOIN lab_equipment e ON e.id=b.equipment_id AND e.deleted=0
        WHERE b.deleted=0 AND b.applicant_id=#{userId} AND b.status IN ('approved','rejected')
          AND b.updated_at>=DATE_SUB(NOW(),INTERVAL 7 DAY)
        UNION ALL
        SELECT CONCAT('BORROW_RETURN_DUE:',b.id,':',#{userId}), 'equipment','BORROW_RETURN_DUE','warning',
          IF(b.end_time<NOW(),'设备归还已逾期','设备即将到期归还'),
          CONCAT(e.name,' · 应于',DATE_FORMAT(b.end_time,'%m月%d日 %H:%i'),'前归还'),
          'equipment_borrow',b.id,b.updated_at,b.end_time,'/equipment','去查看','equipment:view',
          IF(b.end_time<NOW(),1,0),1
        FROM equipment_borrow b JOIN lab_equipment e ON e.id=b.equipment_id AND e.deleted=0
        WHERE b.deleted=0 AND b.applicant_id=#{userId} AND b.status='approved' AND b.return_time IS NULL
          AND b.end_time<=DATE_ADD(NOW(),INTERVAL 24 HOUR)
        UNION ALL
        SELECT CONCAT('MATERIAL_RESULT:',a.id,':',#{userId}), 'material','MATERIAL_RESULT',
          IF(a.status='approved','info','warning'),
          IF(a.status='approved','耗材领用已批准','耗材领用已驳回'),
          CONCAT(m.name,' · ',a.quantity,m.unit),'material_apply',a.id,a.updated_at,NULL,'/materials','查看申请',
          'material:view',0,0
        FROM material_apply a JOIN material_item m ON m.id=a.material_id AND m.deleted=0
        WHERE a.deleted=0 AND a.applicant_id=#{userId} AND a.status IN ('approved','rejected')
          AND a.updated_at>=DATE_SUB(NOW(),INTERVAL 7 DAY)
        """)
    List<WorkbenchNoticeVO> selectStudentNotices(@Param("userId") Long userId);

    @Select("""
        SELECT CONCAT(IF(s.status='resubmitted' OR COALESCE(s.current_version,1)>1,'REPORT_RESUBMITTED:','REPORT_SUBMITTED:'),s.id,':',#{userId}) AS `key`,
          'teaching' category,
          IF(s.status='resubmitted' OR COALESCE(s.current_version,1)>1,'REPORT_RESUBMITTED','REPORT_SUBMITTED') type,
          'warning' level,
          IF(s.status='resubmitted' OR COALESCE(s.current_version,1)>1,'学生重新提交实验报告','收到新的实验报告') title,
          CONCAT(stu.real_name,'提交了《',t.title,'》第',COALESCE(s.current_version,1),'版报告') content,
          'experiment_submission' sourceType,s.id sourceId,s.submitted_at occurredAt,t.deadline dueAt,
          CONCAT('/teaching/reviews/',s.id) route,'去批阅' actionLabel,'teaching:review:view' requiredPermission,
          0 overdue,1 actionRequired
        FROM experiment_submission s
        JOIN experiment_task t ON t.id=s.task_id AND t.deleted=0
        JOIN course c ON c.id=t.course_id AND c.deleted=0
        JOIN sys_user stu ON stu.id=s.student_id AND stu.deleted=0
        WHERE s.deleted=0 AND c.teacher_id=#{userId}
          AND s.status IN ('submitted','late_submitted','resubmitted')
          AND NOT EXISTS (
            SELECT 1 FROM experiment_submission_review r
            WHERE r.submission_id=s.id AND r.submission_version=COALESCE(s.current_version,1)
              AND r.review_status='reviewed' AND r.deleted=0
          )
        UNION ALL
        SELECT CONCAT('TEACHING_RESERVATION_RESULT:',r.id,':',#{userId}), 'reservation','TEACHING_RESERVATION_RESULT',
          IF(r.status='approved','info','warning'),
          CASE r.status WHEN 'approved' THEN '教学预约已通过' WHEN 'rejected' THEN '教学预约已驳回' ELSE '教学预约已取消' END,
          CONCAT(room.name,' · ',DATE_FORMAT(r.start_time,'%m月%d日 %H:%i')),
          'experiment_reservation',r.id,r.updated_at,r.start_time,CONCAT('/teaching/tasks/',r.task_id),'查看预约',
          'teaching:reservation:view',0,0
        FROM experiment_reservation r JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        WHERE r.deleted=0 AND r.teacher_id=#{userId} AND r.status IN ('approved','rejected','cancelled')
          AND r.updated_at>=DATE_SUB(NOW(),INTERVAL 7 DAY)
        """)
    List<WorkbenchNoticeVO> selectTeacherNotices(@Param("userId") Long userId);

    @Select("""
        SELECT CONCAT('BORROW_APPROVAL:',b.id,':',#{userId}) AS `key`, 'equipment' category,'BORROW_APPROVAL' type,
          'warning' level,'设备借用申请待审批' title,
          CONCAT(applicant.real_name,'申请借用',e.name,' · ',DATE_FORMAT(b.start_time,'%m月%d日 %H:%i')) content,
          'equipment_borrow' sourceType,b.id sourceId,b.created_at occurredAt,b.start_time dueAt,
          '/equipment' route,'去审批' actionLabel,'equipment:approve' requiredPermission,0 overdue,1 actionRequired
        FROM equipment_borrow b
        JOIN lab_equipment e ON e.id=b.equipment_id AND e.deleted=0
        JOIN sys_user applicant ON applicant.id=b.applicant_id AND applicant.deleted=0
        WHERE b.deleted=0 AND b.status='pending' AND (#{userId}=0 OR e.manager_id=#{userId})
        UNION ALL
        SELECT CONCAT('ROOM_RESERVATION_APPROVAL:',r.id,':',#{userId}), 'reservation','ROOM_RESERVATION_APPROVAL',
          'warning','场地预约申请待审批',CONCAT(applicant.real_name,'申请',room.name,' · ',DATE_FORMAT(r.start_time,'%m月%d日 %H:%i')),
          'room_reservation',r.id,r.created_at,r.start_time,'/rooms','去审批','room:approve',0,1
        FROM room_reservation r
        JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        JOIN sys_user applicant ON applicant.id=r.applicant_id AND applicant.deleted=0
        WHERE r.deleted=0 AND r.status='pending' AND (#{userId}=0 OR room.manager_id=#{userId})
          AND NOT EXISTS (SELECT 1 FROM experiment_reservation er WHERE er.room_reservation_id=r.id AND er.deleted=0)
        UNION ALL
        SELECT CONCAT('TEACHING_RESERVATION_APPROVAL:',r.id,':',#{userId}), 'reservation','TEACHING_RESERVATION_APPROVAL',
          'warning','教学实验预约待审批',CONCAT(teacher.real_name,'申请',room.name,' · ',DATE_FORMAT(r.start_time,'%m月%d日 %H:%i')),
          'experiment_reservation',r.id,r.created_at,r.start_time,CONCAT('/teaching/tasks/',r.task_id),'去审批',
          'teaching:reservation:approve',0,1
        FROM experiment_reservation r
        JOIN lab_room room ON room.id=r.room_id AND room.deleted=0
        JOIN sys_user teacher ON teacher.id=r.teacher_id AND teacher.deleted=0
        WHERE r.deleted=0 AND r.status='pending' AND (#{userId}=0 OR room.manager_id=#{userId})
        UNION ALL
        SELECT CONCAT('MATERIAL_APPROVAL:',a.id,':',#{userId}), 'material','MATERIAL_APPROVAL','warning',
          '耗材领用申请待审批',CONCAT(applicant.real_name,'申请',m.name,' ',a.quantity,m.unit),
          'material_apply',a.id,a.created_at,NULL,'/materials','去审批','material:view',0,1
        FROM material_apply a
        JOIN material_item m ON m.id=a.material_id AND m.deleted=0
        JOIN sys_user applicant ON applicant.id=a.applicant_id AND applicant.deleted=0
        WHERE a.deleted=0 AND a.status='pending'
        UNION ALL
        SELECT CONCAT('MAINTENANCE_ACTIVE:',o.id,':',#{userId}), 'equipment','MAINTENANCE_ACTIVE',
          IF(o.priority IN ('urgent','high') OR o.updated_at<DATE_SUB(NOW(),INTERVAL 3 DAY),'critical','warning'),
          IF(o.status='pending','设备维修待处理','设备维修处理超期'),CONCAT(e.name,' · ',o.fault_desc),
          'maintenance_order',o.id,o.created_at,NULL,'/equipment','查看维修','equipment:view',
          IF(o.status<>'pending' AND o.updated_at<DATE_SUB(NOW(),INTERVAL 3 DAY),1,0),1
        FROM maintenance_order o JOIN lab_equipment e ON e.id=o.equipment_id AND e.deleted=0
        WHERE o.deleted=0 AND o.status IN ('pending','processing','in_progress')
          AND (#{userId}=0 OR o.handler_id=#{userId} OR (o.handler_id IS NULL AND e.manager_id=#{userId}))
          AND (o.status='pending' OR o.updated_at<DATE_SUB(NOW(),INTERVAL 3 DAY))
        UNION ALL
        SELECT CONCAT('ALARM_ACTIVE:',a.id,':',#{userId}), 'monitor','ALARM_ACTIVE',
          IF(a.alarm_level>=3,'critical','warning'),'运行告警需要关注',
          CONCAT(COALESCE(room.name,'实验室'),' · ',a.alarm_title),
          'alarm_event',a.id,a.last_alarm_time,NULL,'/monitor/alarms','查看告警','monitor:alarm:view',0,1
        FROM alarm_event a LEFT JOIN lab_room room ON room.id=a.laboratory_id AND room.deleted=0
        WHERE a.status IN ('PENDING','CONFIRMED','PROCESSING') AND (#{userId}=0 OR room.manager_id=#{userId})
        UNION ALL
        SELECT CONCAT('MATERIAL_LOW_STOCK:',m.id,':',#{userId}), 'material','MATERIAL_LOW_STOCK','warning',
          '耗材库存不足',CONCAT(m.name,'当前库存',COALESCE(SUM(b.quantity),0),m.unit,'，预警值',m.warning_stock,m.unit),
          'material_item',m.id,MAX(COALESCE(b.updated_at,m.updated_at)),NULL,'/materials','查看库存','material:view',0,1
        FROM material_item m LEFT JOIN material_batch b ON b.material_id=m.id AND b.deleted=0
        WHERE m.deleted=0 AND m.status='enabled'
        GROUP BY m.id,m.name,m.unit,m.warning_stock
        HAVING COALESCE(SUM(b.quantity),0)<=m.warning_stock
        """)
    List<WorkbenchNoticeVO> selectLabManagerNotices(@Param("userId") Long userId);
}
