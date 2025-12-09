package main.java.com.karina.downloadmanager;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;

public class FileValidator {

    private static final String HASH_ALGORITHM = "SHA-512";

    /**
     * @param file Файл для проверки.
     * @param expectedSize Ожидаемый размер файла в байтах, полученный из Content-Length.
     * @throws IOException при ошибках чтения файла.
     * @throws NoSuchAlgorithmException если указанный алгоритм хеширования не поддерживается.
     */
    public void validate(File file, long expectedSize) throws IOException, NoSuchAlgorithmException {
        System.out.println("\n--- Начинается Валидация Файла ---");

        // 1. Проверка размера файла
        long actualSize = file.length();
        checkFileSize(file.getName(), actualSize, expectedSize);

        // 2. Вычисление и вывод хеша
        String hash = calculateHash(file, HASH_ALGORITHM);
        System.out.printf("  [%s] Хеш: %s\n", HASH_ALGORITHM, hash);

        System.out.println("------------------------------------");
    }

    private void checkFileSize(String fileName, long actualSize, long expectedSize) {
        double actualSizeMB = (double) actualSize / (1024 * 1024);
        double expectedSizeMB = (double) expectedSize / (1024 * 1024);

        System.out.printf("  [Размер] Файл: %s\n", fileName);
        System.out.printf("  [Размер] Фактический: %.2f MB (байтов: %d)\n", actualSizeMB, actualSize);
        System.out.printf("  [Размер] Ожидаемый:   %.2f MB (байтов: %d)\n", expectedSizeMB, expectedSize);

        if (actualSize == expectedSize) {
            System.out.println("  [РЕЗУЛЬТАТ] Размера: OK. Размеры совпадают.");
        } else {
            System.err.println("  [РЕЗУЛЬТАТ] Размера: FAILED. Размеры НЕ совпадают!");
        }
    }

    /**
     * @param file Файл для хеширования.
     * @param algorithm Название алгоритма ("SHA-256" или "MD5").
     * @return Шестнадцатеричная строка хеша.
     */
    private String calculateHash(File file, String algorithm) throws IOException, NoSuchAlgorithmException {
        MessageDigest digest = MessageDigest.getInstance(algorithm);

        try (FileInputStream fis = new FileInputStream(file)) {
            byte[] buffer = new byte[8192];
            int bytesRead;
            while ((bytesRead = fis.read(buffer)) != -1) {
                digest.update(buffer, 0, bytesRead);
            }
        }

        byte[] hashBytes = digest.digest();

        StringBuilder hexString = new StringBuilder();
        for (byte b : hashBytes) {
            String hex = Integer.toHexString(0xff & b);
            if (hex.length() == 1) hexString.append('0');
            hexString.append(hex);
        }
        return hexString.toString();
    }
}