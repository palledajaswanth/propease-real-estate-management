package com.realestate.visit.dto;

import jakarta.validation.constraints.NotBlank;

public class UpdateVisitStatusRequest {

    @NotBlank(message = "Status is required")
    private String status; // APPROVED, REJECTED, COMPLETED

    private String listerNotes;

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getListerNotes() { return listerNotes; }
    public void setListerNotes(String listerNotes) { this.listerNotes = listerNotes; }
}
