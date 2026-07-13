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

    @Size(max = 32)
    private String dangerLevel;

    @Size(max = 500)
    private String storageCondition;

    @Size(max = 255)
    private String experiment;

    @Size(max = 128)
    private String experimentPersonnel;

    @Size(max = 32)
    private String labRoom;

    @Size(max = 32)
    private String experimentDate;

    @Size(max = 1000)
    private String imageUrl;

    @Size(max = 500)
    private String description;

    private Long roomId;

    public String getSampleName() { return sampleName; }
    public void setSampleName(String sampleName) { this.sampleName = sampleName; }
    public String getSampleType() { return sampleType; }
    public void setSampleType(String sampleType) { this.sampleType = sampleType; }
    public String getInspectionItem() { return inspectionItem; }
    public void setInspectionItem(String inspectionItem) { this.inspectionItem = inspectionItem; }
    public String getDangerLevel() { return dangerLevel; }
    public void setDangerLevel(String dangerLevel) { this.dangerLevel = dangerLevel; }
    public String getStorageCondition() { return storageCondition; }
    public void setStorageCondition(String storageCondition) { this.storageCondition = storageCondition; }
    public String getExperiment() { return experiment; }
    public void setExperiment(String experiment) { this.experiment = experiment; }
    public String getExperimentPersonnel() { return experimentPersonnel; }
    public void setExperimentPersonnel(String experimentPersonnel) { this.experimentPersonnel = experimentPersonnel; }
    public String getLabRoom() { return labRoom; }
    public void setLabRoom(String labRoom) { this.labRoom = labRoom; }
    public String getExperimentDate() { return experimentDate; }
    public void setExperimentDate(String experimentDate) { this.experimentDate = experimentDate; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Long getRoomId() { return roomId; }
    public void setRoomId(Long roomId) { this.roomId = roomId; }
}
