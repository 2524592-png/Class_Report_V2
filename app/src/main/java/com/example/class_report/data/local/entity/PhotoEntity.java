package com.example.class_report.data.local.entity;

import androidx.room.Entity;
import androidx.room.PrimaryKey;
import androidx.room.ColumnInfo;
import androidx.annotation.NonNull;

@Entity(tableName = "photos")
public class PhotoEntity {

    @NonNull
    @PrimaryKey
    @ColumnInfo(name = "photo_id")
    public String photoId;

    @ColumnInfo(name = "subject_id")
    public String subjectId;

    @ColumnInfo(name = "local_path")
    public String localPath;

    @ColumnInfo(name = "cloud_path")
    public String cloudPath;

    @ColumnInfo(name = "note")
    public String note;

    @ColumnInfo(name = "is_important")
    public boolean isImportant;

    @ColumnInfo(name = "created_at")
    public long createdAt;

    @ColumnInfo(name = "sync_status")
    public String syncStatus;

    @ColumnInfo(name = "deleted_at")
    public Long deletedAt;
}