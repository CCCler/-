package com.hd.lab.system.dto;

import jakarta.validation.constraints.NotBlank;

public class BackupCreateRequest {

    @NotBlank
    private String backupType;

    @NotBlank
    private String filePath;

    public String getBackupType() {
        return backupType;
    }

    public void setBackupType(String backupType) {
        this.backupType = backupType;
    }

    public String getFilePath() {
        return filePath;
    }

    public void setFilePath(String filePath) {
        this.filePath = filePath;
    }
}
