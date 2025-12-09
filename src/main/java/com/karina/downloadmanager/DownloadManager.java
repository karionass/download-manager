package main.java.com.karina.downloadmanager;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public class DownloadManager {

    // Только 2 файла одновременно.
    private static final int MAX_CONCURRENT_FILES = 2;

    private final int threadsPerFile;
    private final int chunkSizeMB;
    private final ExecutorService fileExecutor;

    public DownloadManager(int threadsPerFile, int chunkSizeMB) {
        this.threadsPerFile = threadsPerFile;
        this.chunkSizeMB = chunkSizeMB;
        this.fileExecutor = Executors.newFixedThreadPool(MAX_CONCURRENT_FILES);

        System.out.printf("[Manager] Макс. одновременных файлов: %d\n", MAX_CONCURRENT_FILES);
    }

    public void startDownloads(List<String> urls) {
        if (urls == null || urls.isEmpty()) {
            System.out.println("[Manager] Список URL пуст. Загрузки не начаты.");
            return;
        }

        for (String url : urls) {
            // Отправляем задачу на загрузку каждого файла в очередь. Если пул занят, задача будет ждать, пока не освободится поток
            fileExecutor.submit(() -> {
                try {
                    System.out.printf("\n[Manager] Загрузка файла %s: СТАРТ\n", url);
                    FileDownloader downloader = new FileDownloader(url, threadsPerFile, chunkSizeMB);
                    downloader.download();

                    System.out.printf("\n[Manager] Загрузка файла %s: ЗАВЕРШЕНА\n", url);

                } catch (Exception e) {
                    System.err.printf("\n[Manager] Ошибка при загрузке %s: %s\n", url, e.getMessage());
                }
            });
        }

        fileExecutor.shutdown();
        System.out.println("\n[Manager] Все файлы добавлены в очередь. Ожидание завершения...");

        try {
            boolean finished = fileExecutor.awaitTermination(1, TimeUnit.HOURS);

            if (finished) {
                System.out.println("\n--- ВСЕ ЗАГРУЗКИ УСПЕШНО ЗАВЕРШЕНЫ ---");
            } else {
                System.err.println("\n--- ПРЕДУПРЕЖДЕНИЕ: Не все задачи завершились в установленный срок ---");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.err.println("[Manager] Менеджер был прерван во время ожидания.");
        }
    }
}
