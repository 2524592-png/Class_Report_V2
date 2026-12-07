package com.example.class_report.data.local.database;

import android.content.Context;

import androidx.room.Room;

import com.example.class_report.data.local.dao.PhotoDao;

public class DatabaseClient {

    private static volatile DatabaseClient instance;

    private final AppDatabase appDatabase;

    private DatabaseClient(Context context) {

        appDatabase = Room.databaseBuilder(
                context.getApplicationContext(),
                AppDatabase.class,
                "cesba_database"
        ).build();
    }

    public static DatabaseClient getInstance(Context context) {

        if (instance == null) {

            synchronized (DatabaseClient.class) {

                if (instance == null) {
                    instance = new DatabaseClient(context);
                }
            }
        }

        return instance;
    }

    public AppDatabase getAppDatabase() {
        return appDatabase;
    }

    public PhotoDao getPhotoDao() {
        return appDatabase.photoDao();
    }
}