package com.example.teamdining.domain.user.model;

import java.time.Instant;

public class VisitRecord {
    private String merchantId;
    private Instant visitedAt;

    public VisitRecord() {
    }

    public VisitRecord(String merchantId, Instant visitedAt) {
        this.merchantId = merchantId;
        this.visitedAt = visitedAt;
    }

    public String getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(String merchantId) {
        this.merchantId = merchantId;
    }

    public Instant getVisitedAt() {
        return visitedAt;
    }

    public void setVisitedAt(Instant visitedAt) {
        this.visitedAt = visitedAt;
    }
}