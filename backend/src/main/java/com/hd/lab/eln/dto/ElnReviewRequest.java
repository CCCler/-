package com.hd.lab.eln.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class ElnReviewRequest {

    @NotBlank
    @Size(max = 64)
    private String entryNo;

    @NotBlank
    private String comment;

    private String conclusion;

    public String getEntryNo() { return entryNo; }
    public void setEntryNo(String entryNo) { this.entryNo = entryNo; }
    public String getComment() { return comment; }
    public void setComment(String comment) { this.comment = comment; }
    public String getConclusion() { return conclusion; }
    public void setConclusion(String conclusion) { this.conclusion = conclusion; }
}
