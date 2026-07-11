package com.hd.lab.eln.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ElnNotebookRequest {

    @NotBlank
    @Size(max = 128)
    private String title;

    private Long templateId;

    @Size(max = 255)
    private String experiment;

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public Long getTemplateId() { return templateId; }
    public void setTemplateId(Long templateId) { this.templateId = templateId; }
    public String getExperiment() { return experiment; }
    public void setExperiment(String experiment) { this.experiment = experiment; }
}
