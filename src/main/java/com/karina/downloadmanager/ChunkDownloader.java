package main.java.com.karina.downloadmanager;

import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;

public class ChunkDownloader {

    private final String fileUrl;
    private final int chunkId;
    private final long startByte;
    private final long endByte;
    private final ProgressTracker progressTracker;
    private String filePrefix = "";

    public ChunkDownloader(String fileUrl, int chunkId, long startByte,
                           long endByte, ProgressTracker progressTracker, String fileName) {
        this.fileUrl = fileUrl;
        this.chunkId = chunkId;
        this.startByte = startByte;
        this.endByte = endByte;
        this.progressTracker = progressTracker;
        this.filePrefix = fileName;
    }

    public void download() throws IOException {
        String tempFileName = filePrefix + ".chunk_" + chunkId + ".tmp";
        System.out.printf("Chunk %d: Starting download of bytes %d-%d to %s\n",
                chunkId, startByte, endByte, tempFileName);

        URL urlObj = new URL(fileUrl);
        HttpURLConnection connection = (HttpURLConnection) urlObj.openConnection();
        connection.setRequestProperty("Range", "bytes=" + startByte + "-" + endByte);

        if (connection.getResponseCode() != HttpURLConnection.HTTP_PARTIAL) {
            if (connection.getResponseCode() == HttpURLConnection.HTTP_OK) {
                throw new IOException("Server does not support partial content (Range header failed). Status: " + connection.getResponseCode());
            }
            throw new IOException("Failed to download chunk " + chunkId + ". HTTP Status: " + connection.getResponseCode());
        }

        // --- Запись данных ---
        try (InputStream inputStream = connection.getInputStream();
             FileOutputStream outputStream = new FileOutputStream(tempFileName)) {

            byte[] buffer = new byte[8192];
            int bytesRead;

            while ((bytesRead = inputStream.read(buffer)) != -1) {
                outputStream.write(buffer, 0, bytesRead);
                progressTracker.updateProgress(chunkId, bytesRead);
            }

        } catch (IOException e) {
            throw new IOException("I/O error during chunk " + chunkId + " download: " + e.getMessage(), e);
        } finally {
            connection.disconnect();
        }
    }
}