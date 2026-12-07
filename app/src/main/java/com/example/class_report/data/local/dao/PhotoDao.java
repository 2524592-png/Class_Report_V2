package com.example.class_report.data.local.dao;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.Update;
import androidx.room.Delete;
import androidx.room.Query;

import com.example.class_report.data.local.entity.PhotoEntity;

import java.util.List;

@Dao
public interface PhotoDao {

    @Insert
    void insert(PhotoEntity photo);

    @Update
    void update(PhotoEntity photo);

    @Delete
    void delete(PhotoEntity photo);

    @Query("SELECT * FROM photos ORDER BY created_at DESC")
    List<PhotoEntity> getAllPhotos();

    @Query("SELECT * FROM photos WHERE subject_id = :subjectId ORDER BY created_at DESC")
    List<PhotoEntity> getPhotosBySubject(String subjectId);

    @Query("SELECT * FROM photos WHERE is_important = 1 ORDER BY created_at DESC")
    List<PhotoEntity> getImportantPhotos();

    @Query("UPDATE photos SET deleted_at = :deletedAt WHERE photo_id = :photoId")
    void moveToTrash(String photoId, Long deletedAt);

    @Query("SELECT * FROM photos WHERE deleted_at IS NOT NULL")
    List<PhotoEntity> getDeletedPhotos();

    @Query("UPDATE photos SET deleted_at = NULL WHERE photo_id = :photoId")
    void restorePhoto(String photoId);
}