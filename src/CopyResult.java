/**
 * Класс-сущность, представляющий результат операции копирования файла.
 * Содержит информацию о статусе копирования, контрольных суммах и деталях операции.
 */
public class CopyResult {
    private boolean success;
    private String sourcePath;
    private String destinationPath;
    private long sourceChecksum;
    private long destinationChecksum;
    private long bytesCopied;
    private long totalBytes;
    private String errorMessage;

    /**
     * Конструктор результата копирования
     *
     * @param sourcePath путь к исходному файлу
     * @param destinationPath путь к целевому файлу
     * @param totalBytes общий размер файла в байтах
     */
    public CopyResult(String sourcePath, String destinationPath, long totalBytes) {
        this.sourcePath = sourcePath;
        this.destinationPath = destinationPath;
        this.totalBytes = totalBytes;
        this.success = false;
        this.bytesCopied = 0;
        this.sourceChecksum = 0;
        this.destinationChecksum = 0;
        this.errorMessage = "";
    }

    // Getters and Setters
    public boolean isSuccess() {
        return success;
    }

    public void setSuccess(boolean success) {
        this.success = success;
    }

    public String getSourcePath() {
        return sourcePath;
    }

    public String getDestinationPath() {
        return destinationPath;
    }

    public long getSourceChecksum() {
        return sourceChecksum;
    }

    public void setSourceChecksum(long sourceChecksum) {
        this.sourceChecksum = sourceChecksum;
    }

    public long getDestinationChecksum() {
        return destinationChecksum;
    }

    public void setDestinationChecksum(long destinationChecksum) {
        this.destinationChecksum = destinationChecksum;
    }

    public long getBytesCopied() {
        return bytesCopied;
    }

    public void setBytesCopied(long bytesCopied) {
        this.bytesCopied = bytesCopied;
    }

    public long getTotalBytes() {
        return totalBytes;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage != null ? errorMessage : "";
    }

    /**
     * Вычисляет процент выполнения копирования
     *
     * @return процент выполнения от 0 до 100
     */
    public int getProgressPercent() {
        if (totalBytes <= 0) {
            return 0;
        }
        return (int) ((bytesCopied * 100) / totalBytes);
    }

    /**
     * Проверяет целостность копирования путем сравнения контрольных сумм
     *
     * @return true если контрольные суммы совпадают, иначе false
     */
    public boolean isIntegrityVerified() {
        return sourceChecksum == destinationChecksum && sourceChecksum != 0;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        sb.append("\n========================================\n");
        sb.append("РЕЗУЛЬТАТ КОПИРОВАНИЯ\n");
        sb.append("========================================\n");
        sb.append("Исходный файл: ").append(sourcePath).append("\n");
        sb.append("Целевой файл: ").append(destinationPath).append("\n");
        sb.append("Статус: ").append(success ? "УСПЕШНО" : "ОШИБКА").append("\n");

        if (success) {
            sb.append("Размер файла: ").append(formatBytes(totalBytes)).append("\n");
            sb.append("----------------------------------------\n");
            sb.append("Контрольная сумма (CRC32):\n");
            sb.append("Исходный файл: ").append(sourceChecksum).append("\n");
            sb.append("Целевой файл:  ").append(destinationChecksum).append("\n");
            sb.append("----------------------------------------\n");
            sb.append("Целостность данных: ").append(isIntegrityVerified() ? "ПРОВЕРЕНА" : "НЕ ПРОШЛА ПРОВЕРКУ").append("\n");
        } else {
            sb.append("Сообщение об ошибке: ").append(errorMessage).append("\n");
        }

        sb.append("========================================");
        return sb.toString();
    }

    /**
     * Форматирует размер файла в читаемый вид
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
}