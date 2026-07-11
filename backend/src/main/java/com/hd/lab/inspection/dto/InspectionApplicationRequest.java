package com.hd.lab.inspection.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class InspectionApplicationRequest {

    @NotBlank
    @Size(max = 64)
    private String sampleNo;

    @NotBlank
    @Size(max = 255)
    private String inspectionItem;

    @Size(max = 500)
    private String description;

    public String getSampleNo() { return sampleNo; }
    public void setSampleNo(String sampleNo) { this.sampleNo = sampleNo; }
    public String getInspectionItem() { return inspectionItem; }
    public void setInspectionItem(String inspectionItem) { this.inspectionItem = inspectionItem; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
}
