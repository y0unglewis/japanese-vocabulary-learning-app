package com.example.japanese_vocabulary_learning_app.model;

import java.io.Serializable;

public class Lesson implements Serializable {
    private static final long serialVersionUID = 1L;

    private final int id;
    private final String level;
    private final String name;
    private final int sortOrder;

    public Lesson(int id, String level, String name, int sortOrder) {
        this.id = id;
        this.level = level;
        this.name = name;
        this.sortOrder = sortOrder;
    }

    public int getId() { return id; }
    public String getLevel() { return level; }
    public String getName() { return name; }
    public int getSortOrder() { return sortOrder; }
}
