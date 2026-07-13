package com.hd.lab.inspection.mapper;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface InspectionMapper {

    @Select("""
        SELECT s.id,
               s.sample_no AS sampleNo,
               s.name AS sampleName,
               s.type AS sampleType,
               s.inspection_item AS inspectionItem,
               s.danger_level AS dangerLevel,
               s.storage_condition AS storageCondition,
               s.experiment,
               s.experiment_personnel AS experimentPersonnel,
               s.lab_room AS labRoom,
               s.experiment_date AS experimentDate,
               s.image_url AS imageUrl,
               s.secrecy_level AS secrecyLevel,
               s.status,
               s.owner_id AS ownerId,
               u.real_name AS ownerName,
               DATE_FORMAT(s.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM sample s
        LEFT JOIN sys_user u ON u.id = s.owner_id
        WHERE s.deleted = 0
        ORDER BY s.created_at DESC
        """)
    List<Map<String, Object>> selectSamples();

    @Select("SELECT COUNT(1) FROM sample WHERE deleted = 0 AND id = #{id}")
    long countSampleById(@Param("id") Long id);

    @Insert("""
        INSERT INTO sample
        (sample_no, owner_id, name, type, inspection_item, danger_level, storage_condition,
         experiment, experiment_personnel, lab_room, experiment_date, image_url,
         secrecy_level, status,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{sampleNo}, #{ownerId}, #{name}, #{type}, #{inspectionItem},
         #{dangerLevel}, #{storageCondition}, #{experiment}, #{experimentPersonnel},
         #{labRoom}, #{experimentDate}, #{imageUrl},
         'normal', 'registered',
         NOW(), NOW(), #{ownerId}, #{ownerId}, 0)
        """)
    int insertSample(@Param("sampleNo") String sampleNo, @Param("ownerId") Long ownerId,
                     @Param("name") String name, @Param("type") String type,
                     @Param("inspectionItem") String inspectionItem,
                     @Param("dangerLevel") String dangerLevel,
                     @Param("storageCondition") String storageCondition,
                     @Param("experiment") String experiment,
                     @Param("experimentPersonnel") String experimentPersonnel,
                     @Param("labRoom") String labRoom,
                     @Param("experimentDate") String experimentDate,
                     @Param("imageUrl") String imageUrl);

    @Select("""
        SELECT ia.id,
               ia.application_no AS applicationNo,
               ia.sample_id AS sampleId,
               s.sample_no AS sampleNo,
               s.name AS sampleName,
               ia.test_item AS inspectionItem,
               ia.description,
               ia.status,
               u.real_name AS applicant,
               DATE_FORMAT(ia.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM inspection_application ia
        JOIN sample s ON s.id = ia.sample_id
        LEFT JOIN sys_user u ON u.id = ia.applicant_id
        WHERE ia.deleted = 0
        ORDER BY ia.created_at DESC
        """)
    List<Map<String, Object>> selectApplications();

    @Select("SELECT COUNT(1) FROM inspection_application WHERE deleted = 0 AND id = #{id}")
    long countApplicationById(@Param("id") Long id);

    @Select("SELECT id FROM inspection_application WHERE deleted = 0 AND application_no = #{applicationNo}")
    Long selectApplicationIdByNo(@Param("applicationNo") String applicationNo);

    @Select("SELECT COUNT(1) FROM sample WHERE deleted = 0 AND id = #{id}")
    long countSampleExists(@Param("id") Long id);

    @Select("SELECT id FROM sample WHERE deleted = 0 AND sample_no = #{sampleNo}")
    Long selectSampleIdByNo(@Param("sampleNo") String sampleNo);

    @Select("""
        SELECT s.id,
               s.sample_no AS sampleNo,
               s.name AS sampleName,
               s.type AS sampleType,
               s.inspection_item AS inspectionItem,
               s.danger_level AS dangerLevel,
               s.storage_condition AS storageCondition,
               s.experiment,
               s.experiment_personnel AS experimentPersonnel,
               s.lab_room AS labRoom,
               s.experiment_date AS experimentDate,
               s.image_url AS imageUrl,
               s.status,
               u.real_name AS ownerName,
               DATE_FORMAT(s.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM sample s
        LEFT JOIN sys_user u ON u.id = s.owner_id
        WHERE s.deleted = 0 AND s.sample_no = #{sampleNo}
        """)
    Map<String, Object> selectSampleByNo(@Param("sampleNo") String sampleNo);

    @Select("""
        SELECT ia.application_no AS applicationNo,
               ia.test_item AS inspectionItem,
               ia.description,
               ia.status,
               DATE_FORMAT(ia.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM inspection_application ia
        JOIN sample s ON s.id = ia.sample_id
        WHERE ia.deleted = 0 AND s.sample_no = #{sampleNo}
        ORDER BY ia.created_at DESC
        """)
    List<Map<String, Object>> selectApplicationsBySampleNo(@Param("sampleNo") String sampleNo);

    @Select("""
        SELECT it.task_no AS taskNo,
               it.status,
               it.schedule_date AS scheduleDate,
               u.real_name AS assignee,
               DATE_FORMAT(it.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM inspection_task it
        JOIN inspection_application ia ON ia.id = it.application_id
        JOIN sample s ON s.id = it.sample_id
        LEFT JOIN sys_user u ON u.id = it.assignee_id
        WHERE it.deleted = 0 AND s.sample_no = #{sampleNo}
        ORDER BY it.created_at DESC
        """)
    List<Map<String, Object>> selectTasksBySampleNo(@Param("sampleNo") String sampleNo);

    @Select("""
        SELECT ir.report_no AS reportNo,
               ir.conclusion,
               ir.attachment_url AS attachmentUrl,
               ir.status,
               DATE_FORMAT(ir.created_at, '%Y-%m-%d %H:%i:%s') AS archivedAt
        FROM inspection_report ir
        JOIN inspection_application ia ON ia.id = ir.application_id
        JOIN sample s ON s.id = ia.sample_id
        WHERE ir.deleted = 0 AND s.sample_no = #{sampleNo}
        ORDER BY ir.created_at DESC
        """)
    List<Map<String, Object>> selectReportsBySampleNo(@Param("sampleNo") String sampleNo);

    @Insert("""
        INSERT INTO inspection_application
        (application_no, sample_id, applicant_id, test_item, description, status,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{applicationNo}, #{sampleId}, #{applicantId}, #{inspectionItem}, #{description}, 'pending',
         NOW(), NOW(), #{applicantId}, #{applicantId}, 0)
        """)
    int insertApplication(@Param("applicationNo") String applicationNo,
                          @Param("sampleId") Long sampleId, @Param("applicantId") Long applicantId,
                          @Param("inspectionItem") String inspectionItem,
                          @Param("description") String description);

    @Select("""
        SELECT it.id,
               it.task_no AS taskNo,
               it.application_id AS applicationId,
               it.sample_id AS sampleId,
               s.sample_no AS sampleNo,
               s.name AS sampleName,
               it.assignee_id AS assigneeId,
               u.real_name AS assignee,
               ia.applicant_id AS applicantId,
               au.real_name AS applicant,
               it.schedule_date AS scheduleDate,
               it.status,
               it.result,
               DATE_FORMAT(it.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM inspection_task it
        JOIN sample s ON s.id = it.sample_id
        JOIN inspection_application ia ON ia.id = it.application_id
        LEFT JOIN sys_user u ON u.id = it.assignee_id
        LEFT JOIN sys_user au ON au.id = ia.applicant_id
        WHERE it.deleted = 0
        ORDER BY it.created_at DESC
        """)
    List<Map<String, Object>> selectTasks();

    @Select("SELECT COUNT(1) FROM inspection_task WHERE deleted = 0 AND id = #{id}")
    long countTaskById(@Param("id") Long id);

    @Select("SELECT id FROM inspection_task WHERE deleted = 0 AND task_no = #{taskNo}")
    Long selectTaskIdByNo(@Param("taskNo") String taskNo);

    @Select("SELECT status FROM inspection_task WHERE deleted = 0 AND id = #{id}")
    String selectTaskStatus(@Param("id") Long id);

    @Insert("""
        INSERT INTO inspection_task
        (task_no, application_id, sample_id, status,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (REPLACE(#{taskNo}, 'IA-', 'IT-'), #{applicationId}, #{sampleId}, 'pending',
         NOW(), NOW(), #{operatorId}, #{operatorId}, 0)
        """)
    int insertTask(@Param("taskNo") String taskNo, @Param("applicationId") Long applicationId,
                   @Param("sampleId") Long sampleId, @Param("operatorId") Long operatorId);

    @Update("""
        UPDATE inspection_task
        SET assignee_id = #{assigneeId},
            schedule_date = #{scheduleDate},
            status = 'assigned',
            updated_by = #{operatorId},
            updated_at = NOW()
        WHERE deleted = 0 AND id = #{id} AND status = 'pending'
        """)
    int assignTask(@Param("id") Long id, @Param("assigneeId") Long assigneeId,
                   @Param("scheduleDate") String scheduleDate, @Param("operatorId") Long operatorId);

    @Select("""
        SELECT ir.id,
               ir.report_no AS reportNo,
               ir.application_id AS applicationId,
               s.sample_no AS sampleNo,
               s.name AS sampleName,
               ir.conclusion,
               ir.attachment_url AS attachmentUrl,
               ir.status,
               DATE_FORMAT(ir.created_at, '%Y-%m-%d %H:%i:%s') AS archivedAt
        FROM inspection_report ir
        JOIN inspection_application ia ON ia.id = ir.application_id
        JOIN sample s ON s.id = ia.sample_id
        WHERE ir.deleted = 0
        ORDER BY ir.created_at DESC
        """)
    List<Map<String, Object>> selectReports();

    @Insert("""
        INSERT INTO inspection_report
        (application_id, report_no, conclusion, attachment_url, file_id, status,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{applicationId}, #{reportNo}, #{conclusion}, #{attachmentUrl}, #{fileId}, 'archived',
         NOW(), NOW(), #{operatorId}, #{operatorId}, 0)
        """)
    int insertReport(@Param("applicationId") Long applicationId, @Param("reportNo") String reportNo,
                     @Param("conclusion") String conclusion, @Param("attachmentUrl") String attachmentUrl,
                     @Param("fileId") Long fileId,
                     @Param("operatorId") Long operatorId);

    @Select("SELECT sample_id FROM inspection_task WHERE deleted = 0 AND id = #{id}")
    Long selectSampleIdByTaskId(@Param("id") Long id);

    @Select("SELECT application_id FROM inspection_task WHERE deleted = 0 AND id = #{id}")
    Long selectApplicationIdByTaskId(@Param("id") Long id);

    @Select("SELECT assignee_id FROM inspection_task WHERE deleted = 0 AND id = #{id}")
    Long selectAssigneeIdByTaskId(@Param("id") Long id);

    @Select("""
        SELECT ia.applicant_id
        FROM inspection_task it
        JOIN inspection_application ia ON ia.id = it.application_id
        WHERE it.deleted = 0 AND it.id = #{id}
        """)
    Long selectApplicantIdByTaskId(@Param("id") Long id);

    @Update("""
        UPDATE inspection_task
        SET status = 'completed',
            updated_by = #{operatorId},
            updated_at = NOW()
        WHERE deleted = 0 AND id = #{id}
        """)
    int completeTask(@Param("id") Long id, @Param("operatorId") Long operatorId);

    @Update("UPDATE sample SET deleted = 1 WHERE deleted = 0 AND sample_no = #{sampleNo}")
    int deleteSample(@Param("sampleNo") String sampleNo);

    @Update("UPDATE inspection_application SET deleted = 1 WHERE deleted = 0 AND sample_id = (SELECT id FROM sample WHERE sample_no = #{sampleNo})")
    int deleteApplicationsBySampleNo(@Param("sampleNo") String sampleNo);

    @Update("UPDATE inspection_task SET deleted = 1 WHERE deleted = 0 AND sample_id = (SELECT id FROM sample WHERE sample_no = #{sampleNo})")
    int deleteTasksBySampleNo(@Param("sampleNo") String sampleNo);

    @Update("UPDATE inspection_report ir SET deleted = 1 WHERE deleted = 0 AND EXISTS (SELECT 1 FROM inspection_application ia JOIN sample s ON s.id = ia.sample_id WHERE ia.id = ir.application_id AND s.sample_no = #{sampleNo})")
    int deleteReportsBySampleNo(@Param("sampleNo") String sampleNo);
}
