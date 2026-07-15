package com.hd.lab.eln.mapper;

import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface ElnMapper {

    @Select("""
        SELECT n.id,
               n.notebook_no AS notebookNo,
               n.owner_id AS ownerId,
               u.real_name AS owner,
               n.title,
               n.experiment,
               n.template_id AS templateId,
               n.status,
               DATE_FORMAT(n.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM eln_notebook n
        LEFT JOIN sys_user u ON u.id = n.owner_id
        WHERE n.deleted = 0
        ORDER BY n.created_at DESC
        """)
    List<Map<String, Object>> selectNotebooks();

    @Select("""
        SELECT n.id,
               n.notebook_no AS notebookNo,
               n.owner_id AS ownerId,
               u.real_name AS owner,
               n.title,
               n.experiment,
               n.template_id AS templateId,
               n.status,
               DATE_FORMAT(n.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM eln_notebook n
        LEFT JOIN sys_user u ON u.id = n.owner_id
        WHERE n.deleted = 0 AND n.owner_id = #{ownerId}
        ORDER BY n.created_at DESC
        """)
    List<Map<String, Object>> selectNotebooksByOwner(@Param("ownerId") Long ownerId);

    @Select("SELECT COUNT(1) FROM eln_notebook WHERE deleted = 0 AND id = #{id}")
    long countNotebookById(@Param("id") Long id);

    @Select("SELECT id FROM eln_notebook WHERE deleted = 0 AND notebook_no = #{notebookNo}")
    Long selectNotebookIdByNo(@Param("notebookNo") String notebookNo);

    @Insert("""
        INSERT INTO eln_notebook
        (notebook_no, owner_id, title, experiment, template_id, status,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{notebookNo}, #{ownerId}, #{title}, #{experiment}, #{templateId}, 'active',
         NOW(), NOW(), #{ownerId}, #{ownerId}, 0)
        """)
    int insertNotebook(@Param("notebookNo") String notebookNo,
                       @Param("ownerId") Long ownerId, @Param("title") String title,
                       @Param("experiment") String experiment,
                       @Param("templateId") Long templateId);

    @Select("""
        SELECT e.id,
               e.entry_no AS entryNo,
               e.notebook_id AS notebookId,
               n.notebook_no AS notebookNo,
               n.title AS notebookTitle,
               e.title,
               e.content,
               e.author_id AS authorId,
               u.real_name AS author,
               e.version,
               e.status,
               DATE_FORMAT(e.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt
        FROM eln_entry e
        JOIN eln_notebook n ON n.id = e.notebook_id
        LEFT JOIN sys_user u ON u.id = e.author_id
        WHERE e.deleted = 0
        ORDER BY e.updated_at DESC
        """)
    List<Map<String, Object>> selectEntries();

    @Select("""
        SELECT e.id,
               e.entry_no AS entryNo,
               e.notebook_id AS notebookId,
               n.notebook_no AS notebookNo,
               n.title AS notebookTitle,
               e.title,
               e.content,
               e.author_id AS authorId,
               u.real_name AS author,
               e.version,
               e.status,
               DATE_FORMAT(e.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt
        FROM eln_entry e
        JOIN eln_notebook n ON n.id = e.notebook_id
        LEFT JOIN sys_user u ON u.id = e.author_id
        WHERE e.deleted = 0 AND e.author_id = #{authorId}
        ORDER BY e.updated_at DESC
        """)
    List<Map<String, Object>> selectEntriesByAuthor(@Param("authorId") Long authorId);

    @Select("SELECT COUNT(1) FROM eln_entry WHERE deleted = 0 AND id = #{id}")
    long countEntryById(@Param("id") Long id);

    @Select("SELECT id FROM eln_entry WHERE deleted = 0 AND entry_no = #{entryNo}")
    Long selectEntryIdByNo(@Param("entryNo") String entryNo);

    @Select("""
        SELECT e.id,
               e.entry_no AS entryNo,
               e.notebook_id AS notebookId,
               n.notebook_no AS notebookNo,
               n.title AS notebookTitle,
               e.title,
               e.content,
               e.author_id AS authorId,
               u.real_name AS author,
               e.version,
               e.status,
               DATE_FORMAT(e.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt
        FROM eln_entry e
        JOIN eln_notebook n ON n.id = e.notebook_id
        LEFT JOIN sys_user u ON u.id = e.author_id
        WHERE e.deleted = 0 AND e.entry_no = #{entryNo}
        """)
    Map<String, Object> selectEntryByNo(@Param("entryNo") String entryNo);

    @Select("SELECT MAX(version) FROM eln_entry WHERE deleted = 0 AND id = #{id}")
    Integer selectEntryVersion(@Param("id") Long id);

    @Insert("""
        INSERT INTO eln_entry
        (entry_no, notebook_id, author_id, title, content, version, status,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{entryNo}, #{notebookId}, #{authorId}, #{title}, #{content}, 1, 'draft',
         NOW(), NOW(), #{authorId}, #{authorId}, 0)
        """)
    int insertEntry(@Param("entryNo") String entryNo,
                    @Param("notebookId") Long notebookId, @Param("authorId") Long authorId,
                    @Param("title") String title, @Param("content") String content);

    @Update("""
        UPDATE eln_entry
        SET content = #{content},
            title = #{title},
            version = version + 1,
            status = 'draft',
            updated_by = #{authorId},
            updated_at = NOW()
        WHERE deleted = 0 AND entry_no = #{entryNo}
        """)
    int updateEntryContent(@Param("entryNo") String entryNo,
                           @Param("title") String title,
                           @Param("content") String content,
                           @Param("authorId") Long authorId);

    @Insert("""
        INSERT INTO eln_entry_version
        (entry_id, entry_no, version, title, content, attachments, editor_id, change_summary, created_at)
        SELECT e.id, e.entry_no, e.version, e.title, e.content,
               (SELECT CONCAT('[', GROUP_CONCAT(JSON_OBJECT('fileName', a.file_name, 'filePath', a.file_path)), ']')
                FROM eln_attachment a WHERE a.entry_id = e.id),
               #{editorId}, #{summary}, NOW()
        FROM eln_entry e
        WHERE e.entry_no = #{entryNo} AND e.deleted = 0
        """)
    int insertVersionHistory(@Param("entryNo") String entryNo,
                             @Param("editorId") Long editorId,
                             @Param("summary") String summary);

    @Select("""
        SELECT id, entry_no AS entryNo, version, title, content, attachments,
               editor_id AS editorId,
               change_summary AS changeSummary,
               DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM eln_entry_version
        WHERE entry_no = #{entryNo}
        ORDER BY version DESC
        """)
    List<Map<String, Object>> selectVersionHistory(@Param("entryNo") String entryNo);

    @Select("""
        SELECT e.id,
               e.notebook_id AS notebookId,
               e.title AS entryTitle,
               e.content,
               e.version,
               e.status,
               e.author_id AS authorId,
               u.real_name AS author,
               DATE_FORMAT(e.created_at, '%Y-%m-%d %H:%i:%s') AS createdAt,
               DATE_FORMAT(e.updated_at, '%Y-%m-%d %H:%i:%s') AS updatedAt
        FROM eln_entry e
        LEFT JOIN sys_user u ON u.id = e.author_id
        WHERE e.deleted = 0 AND e.notebook_id = #{notebookId}
        ORDER BY e.updated_at DESC
        """)
    List<Map<String, Object>> selectEntriesByNotebook(@Param("notebookId") Long notebookId);

    @Delete("DELETE FROM eln_attachment WHERE entry_id = #{entryId}")
    int deleteAttachmentsByEntry(@Param("entryId") Long entryId);

    @Select("""
        SELECT a.id,
               a.entry_id AS entryId,
               a.file_name AS fileName,
               a.file_type AS fileType,
               a.file_size AS fileSize,
               a.file_path AS filePath,
               a.uploader_id AS uploaderId,
               DATE_FORMAT(a.created_at, '%Y-%m-%d %H:%i:%s') AS uploadedAt
        FROM eln_attachment a
        WHERE a.entry_id = #{entryId}
        ORDER BY a.created_at DESC
        """)
    List<Map<String, Object>> selectAttachmentsByEntry(@Param("entryId") Long entryId);

    @Insert("""
        INSERT INTO eln_attachment
        (entry_id, file_name, file_type, file_size, file_path, uploader_id, created_at)
        VALUES (#{entryId}, #{fileName}, 'file', 0, #{filePath}, #{uploaderId}, NOW())
        """)
    int insertAttachment(@Param("entryId") Long entryId,
                         @Param("fileName") String fileName,
                         @Param("filePath") String filePath,
                         @Param("uploaderId") Long uploaderId);

    @Insert("""
        INSERT INTO eln_review
        (entry_id, entry_version, reviewer_id, comment, conclusion, status,
         created_at, updated_at, created_by, updated_by, deleted)
        VALUES
        (#{entryId}, #{entryVersion}, #{reviewerId}, #{comment}, #{conclusion}, 'reviewed',
         NOW(), NOW(), #{reviewerId}, #{reviewerId}, 0)
        """)
    int insertReview(@Param("entryId") Long entryId, @Param("entryVersion") Integer entryVersion,
                     @Param("reviewerId") Long reviewerId,
                     @Param("comment") String comment, @Param("conclusion") String conclusion);

    @Select("""
        SELECT r.id,
               r.entry_id AS entryId,
               r.entry_version AS entryVersion,
               r.reviewer_id AS reviewerId,
               u.real_name AS reviewer,
               r.comment,
               r.conclusion,
               r.status,
               DATE_FORMAT(r.created_at, '%Y-%m-%d %H:%i:%s') AS reviewedAt
        FROM eln_review r
        LEFT JOIN sys_user u ON u.id = r.reviewer_id
        WHERE r.deleted = 0 AND r.entry_id = #{entryId}
        ORDER BY r.created_at DESC
        """)
    List<Map<String, Object>> selectReviewsByEntry(@Param("entryId") Long entryId);

    @Update("""
        UPDATE eln_entry
        SET status = #{status},
            updated_by = #{operatorId},
            updated_at = NOW()
        WHERE deleted = 0 AND id = #{id}
        """)
    int updateEntryStatus(@Param("id") Long id, @Param("status") String status,
                          @Param("operatorId") Long operatorId);

    // ---- 模板 ----
    @Select("""
        SELECT id, template_name AS templateName, description,
               sections, status,
               DATE_FORMAT(created_at, '%Y-%m-%d %H:%i:%s') AS createdAt
        FROM eln_template
        WHERE deleted = 0 AND status = 'enabled'
        ORDER BY id
        """)
    List<Map<String, Object>> selectTemplates();

    @Select("""
        SELECT n.id, n.notebook_no AS notebookNo, n.title, n.experiment,
               n.template_id AS templateId,
               t.template_name AS templateName, t.sections AS templateSections
        FROM eln_notebook n
        LEFT JOIN eln_template t ON t.id = n.template_id AND t.deleted = 0
        WHERE n.deleted = 0 AND n.notebook_no = #{notebookNo}
        """)
    Map<String, Object> selectNotebookByNo(@Param("notebookNo") String notebookNo);

    @Select("SELECT COUNT(1) FROM eln_template WHERE deleted = 0 AND id = #{id}")
    long countTemplateById(@Param("id") Long id);

    @Insert("""
        INSERT INTO eln_template
        (template_name, description, sections, status, created_at, updated_at, created_by, updated_by, deleted)
        VALUES (#{templateName}, #{description}, #{sections}, 'enabled', NOW(), NOW(), #{operatorId}, #{operatorId}, 0)
        """)
    int insertTemplate(@Param("templateName") String templateName,
                       @Param("description") String description,
                       @Param("sections") String sections,
                       @Param("operatorId") Long operatorId);
}
