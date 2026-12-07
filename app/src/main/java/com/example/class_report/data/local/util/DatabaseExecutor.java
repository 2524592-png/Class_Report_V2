package com.example.class_report.data.local.util;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DatabaseExecutor {

    private static final ExecutorService executor =
            Executors.newSingleThreadExecutor();

    public static void execute(Runnable task) {
        executor.execute(task);
    }
}