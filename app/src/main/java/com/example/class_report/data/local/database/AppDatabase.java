package com.example.class_report.data.local.database;

import androidx.room.Database;
import androidx.room.RoomDatabase;

import com.example.class_report.data.local.dao.PhotoDao;
import com.example.class_report.data.local.entity.PhotoEntity;

@Database(
        entities = {PhotoEntity.class},
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {

    public abstract PhotoDao photoDao();

}