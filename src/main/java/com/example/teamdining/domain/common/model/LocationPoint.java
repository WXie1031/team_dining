package com.example.teamdining.domain.common.model;

public class LocationPoint {
    private Double lat;
    private Double lng;

    public LocationPoint() {
    }

    public LocationPoint(Double lat, Double lng) {
        this.lat = lat;
        this.lng = lng;
    }

    public Double getLat() {
        return lat;
    }

    public void setLat(Double lat) {
        this.lat = lat;
    }

    public Double getLng() {
        return lng;
    }

    public void setLng(Double lng) {
        this.lng = lng;
    }
}