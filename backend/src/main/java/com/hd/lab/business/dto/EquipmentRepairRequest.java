package com.hd.lab.business.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class EquipmentRepairRequest {

    @NotBlank
    private String faultDesc;

    private String priority = "normal";

    private List<String> images;

    public String getFaultDesc() {
        return faultDesc;
    }

    public void setFaultDesc(String faultDesc) {
        this.faultDesc = faultDesc;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public List<String> getImages() {
        return images;
    }

    public void setImages(List<String> images) {
        this.images = images;
    }
}
