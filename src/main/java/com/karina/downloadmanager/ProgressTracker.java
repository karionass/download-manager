package main.java.com.karina.downloadmanager;

import java.util.concurrent.atomic.AtomicLong;

public class ProgressTracker {

    private final long totalFileSize;
    private final AtomicLong totalBytesDownloaded;
    private final long startTime;

    public ProgressTracker(long totalFileSize) {
        this.totalFileSize = totalFileSize;
        this.totalBytesDownloaded = new AtomicLong(0);
        this.startTime = System.currentTimeMillis();
    }

    /**
     * @param chunkId ID части
     * @param bytesRead Количество байт, прочитанных в текущей итерации
     */
    public void updateProgress(int chunkId, int bytesRead) {
        totalBytesDownloaded.addAndGet(bytesRead);
    }

    /**
     * @param fileName Имя файла для вывода.
     */
    public void displayProgress(String fileName) {
        long downloaded = totalBytesDownloaded.get();
        if (totalFileSize <= 0 || downloaded <= 0) return;

        long currentTime = System.currentTimeMillis();
        double elapsedTimeSeconds = (currentTime - startTime) / 1000.0;

        // Расчет прогресса
        double percentage = (double) downloaded * 100 / totalFileSize;

        // Расчет скорости
        double speedMBps = 0;
        if (elapsedTimeSeconds > 0) {
            // Скорость в байтах/секунду, конвертируем в MB/s
            double speedBps = downloaded / elapsedTimeSeconds;
            speedMBps = speedBps / 1024 / 1024;
        }

        System.out.printf("\r[Progress - %s] %.2f%% [%s] | Speed: %.2f MB/s | Downloaded: %.2f MB",
                fileName,
                percentage,
                getProgressBar(percentage),
                speedMBps,
                (double)downloaded / (1024 * 1024));
    }

    private String getProgressBar(double percentage) {
        int barLength = 40; // Длина индикатора
        int filled = (int) (barLength * percentage / 100);

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < filled; i++) {
            sb.append("#");
        }
        for (int i = filled; i < barLength; i++) {
            sb.append("-");
        }
        return sb.toString();
    }

    public long getTotalBytesDownloaded() {
        return totalBytesDownloaded.get();
    }
}