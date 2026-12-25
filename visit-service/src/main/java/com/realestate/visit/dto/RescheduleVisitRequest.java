package com.realestate.visit.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public class RescheduleVisitRequest {

    @NotNull(message = "New visit date is required")
    private LocalDate visitDate;

    @NotNull(message = "New visit time is required")
    private LocalTime visitTime;

    private String listerNotes;
    private boolean approve = true;

    public LocalDate getVisitDate() { return visitDate; }
    public void setVisitDate(LocalDate visitDate) { this.visitDate = visitDate; }

    public LocalTime getVisitTime() { return visitTime; }
    public void setVisitTime(LocalTime visitTime) { this.visitTime = visitTime; }

    public String getListerNotes() { return listerNotes; }
    public void setListerNotes(String listerNotes) { this.listerNotes = listerNotes; }

    public boolean isApprove() { return approve; }
    public void setApprove(boolean approve) { this.approve = approve; }
}
