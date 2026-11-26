import java.io.*;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.*;
import java.util.zip.CRC32;
import java.util.zip.Checksum;


/**
 * Утилита для копирования больших файлов с использованием NIO FileChannel и ByteBuffer.
 * Предоставляет функциональность для копирования с отображением прогресса и проверкой целостности.
 * Файлы сохраняются в папку "copy" в корне проекта.
 */
public class FileCopyUtility {

    private static final int DEFAULT_BUFFER_SIZE = 1024 * 1024; // 1 MB буфер
    private static final String COPY_DIRECTORY = "copy"; // Имя папки для копий

    /**
     * Копирует файл с использованием FileChannel и ByteBuffer в папку copy проекта
     *
     * @param sourcePath путь к исходному файлу
     * @return объект CopyResult с результатами операции
     */
    public CopyResult copyFileWithProgress(String sourcePath) {
        Path source = Paths.get(sourcePath);

        // Проверка существования исходного файла
        if (!Files.exists(source)) {
            CopyResult result = new CopyResult(sourcePath, "", 0);
            result.setSuccess(false);
            result.setErrorMessage("Исходный файл не существует: " + sourcePath);
            return result;
        }

        // Проверка, не является ли исходный файл директорией
        if (Files.isDirectory(source)) {
            CopyResult result = new CopyResult(sourcePath, "", 0);
            result.setSuccess(false);
            result.setErrorMessage("Исходный путь является директорией, а не файлом: " + sourcePath);
            return result;
        }

        try {
            // Создание пути к папке copy в корне проекта
            Path copyDir = Paths.get(COPY_DIRECTORY);

            // Создание папки copy, если она не существует
            if (!Files.exists(copyDir)) {
                Files.createDirectories(copyDir);
                System.out.println("Создана папка для копий: " + copyDir.toAbsolutePath());
            }

            // Формирование пути к целевому файлу с тем же именем в папке copy
            String fileName = source.getFileName().toString();
            Path destination = copyDir.resolve(fileName);

            // Проверка, не пытаемся ли мы перезаписать исходный файл
            if (source.equals(destination)) {
                CopyResult result = new CopyResult(sourcePath, destination.toString(), 0);
                result.setSuccess(false);
                result.setErrorMessage("Исходный и целевой файлы совпадают");
                return result;
            }

            long fileSize = Files.size(source);
            CopyResult result = new CopyResult(sourcePath, destination.toString(), fileSize);

            // Копирование файла с отображением прогресса
            copyWithNio(source, destination, result);

            if (result.isSuccess()) {
                // Вычисление контрольных сумм для проверки целостности
                System.out.println("\nВычисление контрольных сумм...");
                result.setSourceChecksum(calculateChecksum(source));
                result.setDestinationChecksum(calculateChecksum(destination));
            }

            return result;

        } catch (IOException e) {
            CopyResult result = new CopyResult(sourcePath, "", 0);
            result.setSuccess(false);
            result.setErrorMessage("Ошибка при копировании файла: " + e.getMessage());
            return result;
        }
    }

    /**
     * Выполняет копирование файла с использованием NIO и отображает прогресс
     *
     * @param source путь к исходному файлу
     * @param destination путь к целевому файлу
     * @param result объект для хранения результата
     * @throws IOException при ошибках ввода-вывода
     */
    private void copyWithNio(Path source, Path destination, CopyResult result) throws IOException {
        // Использование try-with-resources для автоматического закрытия ресурсов
        try (FileChannel sourceChannel = FileChannel.open(source, StandardOpenOption.READ);
             FileChannel destChannel = FileChannel.open(destination,
                     StandardOpenOption.CREATE,
                     StandardOpenOption.WRITE,
                     StandardOpenOption.TRUNCATE_EXISTING)) {

            // Создание буфера для данных
            ByteBuffer buffer = ByteBuffer.allocateDirect(DEFAULT_BUFFER_SIZE);
            long totalBytesRead = 0;
            int lastProgress = -1;

            System.out.println("\n========================================");
            System.out.println("НАЧАЛО КОПИРОВАНИЯ");
            System.out.println("========================================");
            System.out.println("Исходный файл: " + source.toString());
            System.out.println("Целевой файл: " + destination.toString());
            System.out.println("Размер файла: " + formatBytes(result.getTotalBytes()));
            System.out.println("Размер буфера: " + DEFAULT_BUFFER_SIZE / 1024 + " KB");

            // Чтение и запись данных
            int bytesRead;
            while ((bytesRead = sourceChannel.read(buffer)) > 0) {
                buffer.flip(); // Переключение буфера в режим чтения

                // Запись данных в целевой файл
                while (buffer.hasRemaining()) {
                    destChannel.write(buffer);
                }

                buffer.clear(); // Очистка буфера для следующего чтения

                // Обновление прогресса
                totalBytesRead += bytesRead;
                result.setBytesCopied(totalBytesRead);

                // Отображение прогресса
                int currentProgress = result.getProgressPercent();
                if (currentProgress > lastProgress) {
                    displayProgress(currentProgress);
                    lastProgress = currentProgress;
                }
            }

            System.out.println("\n\n========================================");
            System.out.println("КОПИРОВАНИЕ ЗАВЕРШЕНО");
            System.out.println("========================================");
            result.setSuccess(true);

        } catch (IOException e) {
            result.setSuccess(false);
            result.setErrorMessage("Ошибка при копировании через NIO: " + e.getMessage());
            throw e;
        }
    }

    /**
     * Отображает прогресс копирования в консоли
     *
     * @param progress процент выполнения
     */
    private void displayProgress(int progress) {
        // Создание строки прогресса
        int barLength = 50;
        int filledLength = (int) (barLength * progress / 100.0);

        StringBuilder bar = new StringBuilder("[");
        for (int i = 0; i < barLength; i++) {
            if (i < filledLength) {
                bar.append("=");
            } else if (i == filledLength) {
                bar.append(">");
            } else {
                bar.append(" ");
            }
        }
        bar.append("] ").append(progress).append("%");

        // Возврат каретки для обновления строки
        System.out.print("\r" + bar.toString());
        System.out.flush();
    }

    /**
     * Вычисляет контрольную сумму CRC32 для файла
     *
     * @param filePath путь к файлу
     * @return контрольная сумма CRC32
     * @throws IOException при ошибках чтения файла
     */
    public long calculateChecksum(Path filePath) throws IOException {
        Checksum checksum = new CRC32();

        // Использование try-with-resources для автоматического закрытия ресурсов
        try (InputStream inputStream = Files.newInputStream(filePath);
             BufferedInputStream bufferedStream = new BufferedInputStream(inputStream)) {

            byte[] buffer = new byte[DEFAULT_BUFFER_SIZE];
            int bytesRead;

            while ((bytesRead = bufferedStream.read(buffer)) != -1) {
                checksum.update(buffer, 0, bytesRead);
            }
        }

        return checksum.getValue();
    }

    /**
     * Форматирует размер файла в удобочитаемый вид
     *
     * @param bytes размер в байтах
     * @return отформатированная строка
     */
    private String formatBytes(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        } else if (bytes < 1024 * 1024) {
            return String.format("%.2f KB", bytes / 1024.0);
        } else if (bytes < 1024 * 1024 * 1024) {
            return String.format("%.2f MB", bytes / (1024.0 * 1024));
        } else {
            return String.format("%.2f GB", bytes / (1024.0 * 1024 * 1024));
        }
    }

    /**
     * Возвращает путь к папке с копиями
     *
     * @return абсолютный путь к папке copy
     */
    public String getCopyDirectoryPath() {
        return Paths.get(COPY_DIRECTORY).toAbsolutePath().toString();
    }
}