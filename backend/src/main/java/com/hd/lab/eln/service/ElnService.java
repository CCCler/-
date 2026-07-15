package com.hd.lab.eln.service;

import com.hd.lab.common.BusinessException;
import com.hd.lab.common.ErrorCode;
import com.hd.lab.eln.dto.ElnEntryRequest;
import com.hd.lab.eln.dto.ElnNotebookRequest;
import com.hd.lab.eln.dto.ElnReviewRequest;
import com.hd.lab.eln.mapper.ElnMapper;
import com.hd.lab.security.LoginUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ElnService {

    private static final DateTimeFormatter NO_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final Set<String> VALID_CONCLUSIONS = Set.of("approved", "rejected", "revision");

    private final ElnMapper elnMapper;

    public ElnService(ElnMapper elnMapper) {
        this.elnMapper = elnMapper;
    }

    public List<Map<String, Object>> notebooks(LoginUser user) {
        if (isStudentOrResearcher(user)) {
            return elnMapper.selectNotebooksByOwner(user.getUserId());
        }
        return elnMapper.selectNotebooks();
    }

    public Map<String, Object> notebookDetail(String notebookNo) {
        Map<String, Object> nb = elnMapper.selectNotebookByNo(notebookNo);
        if (nb == null) {
            throw badRequest("notebook not found");
        }
        return nb;
    }

    @Transactional
    public Map<String, Object> createNotebook(ElnNotebookRequest request, Long ownerId) {
        String notebookNo = nextNo("NB");
        elnMapper.insertNotebook(notebookNo, ownerId, request.getTitle(),
                request.getExperiment(), request.getTemplateId());
        return Map.of("notebookNo", notebookNo);
    }

    public List<Map<String, Object>> entries(LoginUser user) {
        if (isStudentOrResearcher(user)) {
            return elnMapper.selectEntriesByAuthor(user.getUserId());
        }
        return elnMapper.selectEntries();
    }

    private boolean isStudentOrResearcher(LoginUser user) {
        if (user == null) return false;
        return user.getRoles().contains("ROLE_STUDENT") || user.getRoles().contains("ROLE_RESEARCHER");
    }

    @Transactional
    public Map<String, Object> createEntry(ElnEntryRequest request, Long authorId) {
        Long notebookId = elnMapper.selectNotebookIdByNo(request.getNotebookNo());
        if (notebookId == null) {
            throw badRequest("notebook not found");
        }
        String entryNo = nextNo("ELN");
        elnMapper.insertEntry(entryNo, notebookId, authorId, request.getTitle(), request.getContent());
        Long entryId = elnMapper.selectEntryIdByNo(entryNo);
        if (request.getAttachmentUrl() != null && !request.getAttachmentUrl().isBlank() && entryId != null) {
            for (String filePath : request.getAttachmentUrl().split(",")) {
                String trimmed = filePath.trim();
                if (!trimmed.isEmpty()) {
                    String fileName = trimmed.contains("/") ? trimmed.substring(trimmed.lastIndexOf("/") + 1) : trimmed;
                    elnMapper.insertAttachment(entryId, fileName, trimmed, authorId);
                }
            }
        }
        elnMapper.insertVersionHistory(entryNo, authorId, "创建记录 v1");
        return Map.of("entryNo", entryNo, "version", 1);
    }

    @Transactional
    public Map<String, Object> updateEntry(String entryNo, String title, String content,
                                            String attachmentUrl, Long authorId) {
        Long entryId = elnMapper.selectEntryIdByNo(entryNo);
        if (entryId == null) {
            throw badRequest("entry not found");
        }
        elnMapper.insertVersionHistory(entryNo, authorId, "编辑保存");
        elnMapper.updateEntryContent(entryNo, title, content, authorId);
        // 更新附件：先删旧的，再加新的
        elnMapper.deleteAttachmentsByEntry(entryId);
        if (attachmentUrl != null && !attachmentUrl.isBlank()) {
            for (String filePath : attachmentUrl.split(",")) {
                String trimmed = filePath.trim();
                if (!trimmed.isEmpty()) {
                    String fileName = trimmed.contains("/") ? trimmed.substring(trimmed.lastIndexOf("/") + 1) : trimmed;
                    elnMapper.insertAttachment(entryId, fileName, trimmed, authorId);
                }
            }
        }
        Map<String, Object> updated = elnMapper.selectEntryByNo(entryNo);
        return Map.of("entryNo", entryNo, "version", updated != null ? updated.get("version") : 0);
    }

    public Map<String, Object> versions(String entryNo) {
        Map<String, Object> entry = elnMapper.selectEntryByNo(entryNo);
        if (entry == null) {
            throw badRequest("entry not found");
        }
        entry.put("reviews", elnMapper.selectReviewsByEntry((Long) entry.get("id")));
        entry.put("attachments", elnMapper.selectAttachmentsByEntry((Long) entry.get("id")));
        entry.put("versionHistory", elnMapper.selectVersionHistory(entryNo));
        return entry;
    }

    @Transactional
    public Map<String, Object> createReview(ElnReviewRequest request, Long reviewerId) {
        Long entryId = elnMapper.selectEntryIdByNo(request.getEntryNo());
        if (entryId == null) {
            throw badRequest("entry not found");
        }
        String conclusion = request.getConclusion();
        if (conclusion != null && !VALID_CONCLUSIONS.contains(conclusion)) {
            throw badRequest("conclusion must be approved, rejected or revision");
        }
        Integer currentVersion = elnMapper.selectEntryVersion(entryId);
        elnMapper.insertReview(entryId, currentVersion != null ? currentVersion : 1, reviewerId, request.getComment(), conclusion);
        String entryStatus = "revision".equals(conclusion) ? "draft" : "reviewed";
        elnMapper.updateEntryStatus(entryId, entryStatus, reviewerId);
        return Map.of("entryNo", request.getEntryNo(), "version", currentVersion, "status", "reviewed");
    }

    public List<Map<String, Object>> templates() {
        return elnMapper.selectTemplates();
    }

    @Transactional
    public Map<String, Object> createTemplate(String templateName, String description, String sections, Long operatorId) {
        elnMapper.insertTemplate(templateName, description, sections, operatorId);
        return Map.of("templateName", templateName, "status", "enabled");
    }

    public Map<String, Object> uploadFile(MultipartFile file, Long uploaderId) {
        try {
            String userDir = System.getProperty("user.dir");
            Path uploadDir = Paths.get(userDir, "uploads", "eln");
            Files.createDirectories(uploadDir);
            String originalName = file.getOriginalFilename();
            String savedName = originalName != null ? originalName : "file";
            Path targetPath = uploadDir.resolve(savedName);
            file.transferTo(targetPath.toFile());
            return Map.of("fileName", originalName, "filePath", savedName, "fileSize", file.getSize());
        } catch (IOException e) {
            throw new BusinessException(ErrorCode.SERVER_ERROR, "文件上传失败: " + e.getMessage());
        }
    }

    private String nextNo(String prefix) {
        String suffix = UUID.randomUUID().toString().replace("-", "").substring(0, 6).toUpperCase();
        return prefix + "-" + LocalDateTime.now().format(NO_TIME_FORMATTER) + "-" + suffix;
    }

    private BusinessException badRequest(String message) {
        return new BusinessException(ErrorCode.BAD_REQUEST, message);
    }
}
