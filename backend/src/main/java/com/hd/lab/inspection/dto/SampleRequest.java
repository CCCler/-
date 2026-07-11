package com.hd.lab.inspection.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class SampleRequest {

    @NotBlank
    @Size(max = 128)
    private String sampleName;

    @NotBlank
    @Size(max = 64)
    private String sampleType;

    @Size(max = 255)
    private String inspectionItem;

    @Size(max = 500)
    private String description;

    private Long roomId;

    public String getSampleName() { return sampleName; }
    public void setSampleName(String sampleName) { this.sampleName = sampleName; }
    public String getSampleType() { return sampleType; }
    public void setSampleType(String sampleType) { this.sampleType = sampleType; }
    public String getInspectionItem() { return inspectionItem; }
    public void setInspectionItem(String inspectionItem) { this.inspectionItem = inspectionItem; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
}
