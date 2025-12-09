package main.java.com.karina.downloadmanager;

import java.util.ArrayList;
import java.util.List;

public class Main {
    private static final int DEFAULT_THREADS = 8;
    private static final int DEFAULT_CHUNK_SIZE_MB = 1;

    public static void main(String[] args) {
        if (args.length < 1) {
            printUsageAndExit();
            return;
        }

        int threadsPerFile = DEFAULT_THREADS;
        int chunkSizeMB = DEFAULT_CHUNK_SIZE_MB;
        List<String> urls = new ArrayList<>();

        // --- 1. Логика парсинга аргументов командной строки ---
        for (int i = 0; i < args.length; i++) {
            String arg = args[i];

            try {
                if (arg.equals("--threads")) {
                    if (i + 1 < args.length) {
                        threadsPerFile = Integer.parseInt(args[i + 1]);
                        i++;
                    } else {
                        System.err.println("Ошибка: Опция --threads требует указания числа.");
                        printUsageAndExit();
                        return;
                    }
                } else if (arg.equals("--chunk-size")) {
                    if (i + 1 < args.length) {
                        chunkSizeMB = Integer.parseInt(args[i + 1]);
                        i++;
                    } else {
                        System.err.println("Ошибка: Опция --chunk-size требует указания числа.");
                        printUsageAndExit();
                        return;
                    }
                } else {
                    urls.add(arg);
                }
            } catch (NumberFormatException e) {
                System.err.printf("Ошибка: Значение '%s' для опции %s должно быть целым числом.\n", args[i + 1], arg);
                printUsageAndExit();
                return;
            }
        }

        // --- 2. Валидация и запуск ---
        if (urls.isEmpty()) {
            System.err.println("Ошибка: Не указаны URL-адреса для загрузки.");
            printUsageAndExit();
            return;
        }

        if (threadsPerFile <= 0 || chunkSizeMB <= 0) {
            System.err.println("Ошибка: Количество потоков и размер части должны быть положительными числами.");
            return;
        }

        System.out.printf("--- Менеджер Загрузок Запущен ---\n");
        System.out.printf("  URLs в очереди: %d\n", urls.size());
        System.out.printf("  Настройки: Потоков на файл=%d, Размер части=%d MB\n", threadsPerFile, chunkSizeMB);
        System.out.println("--------------------------------");

        // --- 3. Запуск DownloadManager ---
        try {
            DownloadManager manager = new DownloadManager(threadsPerFile, chunkSizeMB);
            manager.startDownloads(urls);
        } catch (Exception e) {
            System.err.println("Критическая ошибка при запуске менеджера: " + e.getMessage());
        }
    }

    private static void printUsageAndExit() {
        System.out.println("\nИспользование: java Main <URL1> [URL2] [...] [ОПЦИИ]");
        System.out.println("Опции:");
        System.out.println("  --threads N      Количество потоков для загрузки частей каждого файла (по умолчанию: " + DEFAULT_THREADS + ")");
        System.out.println("  --chunk-size M   Размер каждой части в мегабайтах (MB) (по умолчанию: " + DEFAULT_CHUNK_SIZE_MB + ")");
        System.out.println("\nПример: java Main http://example.com/file1.zip http://example.com/file2.pdf --threads 4 --chunk-size 2");
    }
}
