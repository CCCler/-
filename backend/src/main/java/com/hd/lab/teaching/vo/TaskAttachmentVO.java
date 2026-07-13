package com.hd.lab.teaching.vo;

public record TaskAttachmentVO(
    Long id,
    Long fileId,
    String fileName,
    String fileType,
    Long fileSize
) {
}
