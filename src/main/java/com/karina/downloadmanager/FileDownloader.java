package main.java.com.karina.downloadmanager;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class FileDownloader {

    private final String url;
    private final int threadsPerFile;
    private final long chunkSize;
    private long fileSize = 0;
    private ProgressTracker progressTracker;

    public FileDownloader(String url, int threadsPerFile, int chunkSizeMB) {
        this.url = url;
        this.threadsPerFile = threadsPerFile;
        this.chunkSize = (long) chunkSizeMB * 1024 * 1024;
    }

    public void download() throws Exception {
        String fileName = getFileName(url);
        Path outputPath = Paths.get(fileName);

        System.out.printf("  [File] URL: %s\n", url);
        System.out.printf("  [File] Output: %s\n", fileName);

        fileSize = getFileSize(url);
        if (fileSize <= 0) {
            throw new IOException("Не удалось определить размер файла или файл недоступен.");
        }

        // Расчет разбиения на части
        int numberOfChunks = (int) Math.ceil((double) fileSize / chunkSize);
        System.out.printf("  [File] Размер: %.2f MB. Разбиение на %d частей по ~%.2f MB\n",
                (double)fileSize / (1024 * 1024), numberOfChunks, (double)chunkSize / (1024 * 1024));

        // Инициализация синхронизаторов и пула потоков
        CountDownLatch latch = new CountDownLatch(numberOfChunks);
        ExecutorService executor = Executors.newFixedThreadPool(threadsPerFile);
        this.progressTracker = new ProgressTracker(fileSize);

        // Запуск потока для отображения прогресса
        Thread progressThread = new Thread(() -> {
            try {
                while (progressTracker.getTotalBytesDownloaded() < fileSize) {
                    progressTracker.displayProgress(fileName);
                    Thread.sleep(200);
                }
                progressTracker.displayProgress(fileName); // Финальное обновление
                System.out.println();
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
        }, "progress-" + fileName);
        progressThread.setDaemon(true);
        progressThread.start();

        // Запуск загрузки каждой части параллельно
        for (int i = 0; i < numberOfChunks; i++) {
            long startByte = i * chunkSize;
            long endByte = Math.min(startByte + chunkSize - 1, fileSize - 1);

            final int chunkId = i;
            final long finalStartByte = startByte;
            final long finalEndByte = endByte;
            final String filePrefix = fileName;

            executor.submit(() -> {
                try {
                    ChunkDownloader chunkDownloader = new ChunkDownloader(
                            url,
                            chunkId,
                            finalStartByte,
                            finalEndByte,
                            progressTracker,
                            filePrefix
                    );
                    chunkDownloader.download();

                } catch (IOException e) {
                    System.err.printf("\n[ERROR]  Часть %d не загружена: %s\n", chunkId, e.getMessage());
                } finally {
                    latch.countDown();
                }
            });
        }

        // Ожидание завершения всех частей
        latch.await();
        executor.shutdownNow();

        try {
            Thread.sleep(100);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        // Сборка файла
        assembleFile(outputPath, numberOfChunks);

        // Валидация
        FileValidator validator = new FileValidator();
        validator.validate(outputPath.toFile(), fileSize);
    }

    private long getFileSize(String fileUrl) throws IOException {
        URL urlObj = new URL(fileUrl);
        HttpURLConnection connection = (HttpURLConnection) urlObj.openConnection();
        connection.setRequestMethod("HEAD");

        connection.connect();

        if (connection.getResponseCode() != HttpURLConnection.HTTP_OK && connection.getResponseCode() != HttpURLConnection.HTTP_PARTIAL) {
            throw new IOException("Не удалось получить информацию о файле. HTTP Status: " + connection.getResponseCode());
        }

        long size = connection.getContentLengthLong();
        connection.disconnect();
        return size;
    }

    private String getFileName(String fileUrl) {
        try {
            URL urlObj = new URL(fileUrl);
            String path = urlObj.getPath();
            return path.substring(path.lastIndexOf('/') + 1);
        } catch (Exception e) {
            return "downloaded_file.bin";
        }
    }

    private void assembleFile(Path outputFile, int numberOfChunks) throws IOException {
        System.out.println("\n=== Начинается Сборка Файла (внутри FileDownloader) ===");
        System.out.printf("  [Assembler] Сборка %d частей в %s\n", numberOfChunks, outputFile.getFileName());
        String filePrefix = outputFile.getFileName().toString();

        try (FileOutputStream output = new FileOutputStream(outputFile.toFile())) {

            for (int i = 0; i < numberOfChunks; i++) {
                Path chunkPath = Paths.get(filePrefix + ".chunk_" + i + ".tmp");

                if (Files.exists(chunkPath)) {
                    Files.copy(chunkPath, output);
                    Files.delete(chunkPath);
                } else {
                    System.err.printf("ОШИБКА: Временный файл %s не найден! Сборка будет неполной.\n", chunkPath.getFileName());
                    throw new IOException("Отсутствует временный файл: " + chunkPath.getFileName());
                }
            }
        }
        System.out.println("Сборка завершена, временные файлы удалены.");
    }
}