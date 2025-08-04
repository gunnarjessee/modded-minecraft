package com.lostboydev.toomanytask;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class TodoItem {
    private final UUID id;
    private String text;
    private boolean completed;
    private long createdAt;
    private long completedAt;

    public TodoItem(String text) {
        this.id = UUID.randomUUID();
        this.text = text;
        this.completed = false;
        this.createdAt = System.currentTimeMillis();
        this.completedAt = 0;
    }

    public TodoItem(UUID id, String text, boolean completed, long createdAt, long completedAt) {
        this.id = id;
        this.text = text;
        this.completed = completed;
        this.createdAt = createdAt;
        this.completedAt = completedAt;
    }

    public UUID getId() {
        return id;
    }

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
        this.completedAt = completed ? System.currentTimeMillis() : 0;
    }

    public long getCreatedAt() {
        return createdAt;
    }

    public long getCompletedAt() {
        return completedAt;
    }

    public CompoundTag toNBT() {
        CompoundTag tag = new CompoundTag();
        tag.putUUID("id", id);
        tag.putString("text", text);
        tag.putBoolean("completed", completed);
        tag.putLong("createdAt", createdAt);
        tag.putLong("completedAt", completedAt);
        return tag;
    }

    public static TodoItem fromNBT(CompoundTag tag) {
        return new TodoItem(
            tag.getUUID("id"),
            tag.getString("text"),
            tag.getBoolean("completed"),
            tag.getLong("createdAt"),
            tag.getLong("completedAt")
        );
    }
} 