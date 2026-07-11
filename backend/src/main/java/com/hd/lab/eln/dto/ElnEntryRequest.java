package com.hd.lab.eln.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ElnEntryRequest {

    @NotBlank
    @Size(max = 64)
    private String notebookNo;

    @NotBlank
    @Size(max = 128)
    private String title;

    private String content;

    private String attachmentUrl;

    public String getNotebookNo() { return notebookNo; }
    public void setNotebookNo(String notebookNo) { this.notebookNo = notebookNo; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getAttachmentUrl() { return attachmentUrl; }
    public void setAttachmentUrl(String attachmentUrl) { this.attachmentUrl = attachmentUrl; }
}
