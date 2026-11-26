package com.rate.limiters.ratelimiters.models;

import java.sql.Date;

public class SampleModel {
    String id;
    String name;
    String resource;
    Date createdAt;

    public SampleModel(String id, String name, String resource, Date createdAt) {
        this.id = id;
        this.name = name;
        this.resource = resource;
        this.createdAt = createdAt;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getResource() {
        return resource;
    }

    public Date getCreatedAt() {
        return createdAt;
    }
}
