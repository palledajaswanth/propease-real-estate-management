package com.realestate.enquiry.dto;

import jakarta.validation.constraints.NotBlank;

public class ReplyEnquiryRequest {

    @NotBlank(message = "Reply message is required")
    private String reply;

    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }
}
