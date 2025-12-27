package com.example.teamdining.domain.scoring.model;

import java.util.Map;

public class ScoreResult {
    private String merchantId;
    private double totalScore;
    private Map<String, Double> factorScores;
    private String explanation;
    private boolean boredomRisk;

    public String getMerchantId() {
        return merchantId;
    }

    public void setMerchantId(String merchantId) {
        this.merchantId = merchantId;
    }

    public double getTotalScore() {
        return totalScore;
    }

    public void setTotalScore(double totalScore) {
        this.totalScore = totalScore;
    }

    public Map<String, Double> getFactorScores() {
        return factorScores;
    }

    public void setFactorScores(Map<String, Double> factorScores) {
        this.factorScores = factorScores;
    }

    public String getExplanation() {
        return explanation;
    }

    public void setExplanation(String explanation) {
        this.explanation = explanation;
    }

    public boolean isBoredomRisk() {
        return boredomRisk;
    }

    public void setBoredomRisk(boolean boredomRisk) {
        this.boredomRisk = boredomRisk;
    }
}