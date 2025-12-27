package com.example.teamdining.domain.team.model;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class Team {
    private String id = UUID.randomUUID().toString();
    private String name;
    private String creatorId;
    private List<String> memberIds = new ArrayList<>();

    public Team() {
    }

    public Team(String name, String creatorId) {
        this.name = name;
        this.creatorId = creatorId;
        this.memberIds.add(creatorId);
    }

    public String getId() {
        return id;
    }
    
    public void setId(String id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCreatorId() {
        return creatorId;
    }

    public void setCreatorId(String creatorId) {
        this.creatorId = creatorId;
    }

    public List<String> getMemberIds() {
        return memberIds;
    }
}