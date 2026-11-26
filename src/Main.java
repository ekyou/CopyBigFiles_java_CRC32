import java.io.File;
import java.util.Scanner;
import java.util.function.Consumer;

/**
 * Главный класс приложения для копирования больших файлов.
 * Обеспечивает взаимодействие с пользователем через консоль.
 * Файлы копируются в папку "copy" в корне проекта.
 */
public class Main {

    /**
     * Точка входа в приложение
     */
    public static void main(String[] args) {
        System.out.println("===========================================");
        System.out.println("   Утилита для копирования больших файлов   ");
        System.out.println("===========================================\n");

        String sourcePath;

        // Использование лямбда-выражения для обработки ввода
        Consumer<String> promptMessage = message -> System.out.print(message);

        try (Scanner scanner = new Scanner(System.in)) {
            promptMessage.accept("Введите путь к исходному файлу: ");
            sourcePath = scanner.nextLine().trim();
        }

        // Проверка существования исходного файла
        File sourceFile = new File(sourcePath);
        if (!sourceFile.exists()) {
            System.err.println("\nОшибка: Исходный файл не существует: " + sourcePath);
            System.err.println("Пожалуйста, проверьте правильность пути.");
            return;
        }

        if (sourceFile.isDirectory()) {
            System.err.println("\nОшибка: Указанный путь является директорией, а не файлом: " + sourcePath);
            System.err.println("Пожалуйста, укажите путь к файлу, а не к директории.");
            return;
        }

        // Создание экземпляра утилиты и выполнение копирования
        FileCopyUtility copyUtility = new FileCopyUtility();

        System.out.println("\nИнформация о копировании:");
        System.out.println("Файл будет скопирован в папку: " + copyUtility.getCopyDirectoryPath());
        System.out.println("Имя файла останется без изменений");

        long startTime = System.currentTimeMillis();
        CopyResult result = copyUtility.copyFileWithProgress(sourcePath);
        long endTime = System.currentTimeMillis();

        System.out.println("\n");

        // Использование лямбда-выражения для обработки результата
        Consumer<CopyResult> displayResult = res -> {
            System.out.println(res);
            if (res.isSuccess()) {
                double timeSeconds = (endTime - startTime) / 1000.0;
                System.out.printf("\nВремя выполнения: %.2f секунд\n", timeSeconds);

                if (res.isIntegrityVerified()) {
                    System.out.println("\nКОПИРОВАНИЕ УСПЕШНО ЗАВЕРШЕНО!");
                    System.out.println("Целостность данных ПОДТВЕРЖДЕНА!");
                    System.out.println("Файл сохранен в: " + res.getDestinationPath());
                } else {
                    System.out.println("\nВНИМАНИЕ: Контрольные суммы не совпадают!");
                    System.out.println("Данные могут быть повреждены. Рекомендуется повторить копирование.");
                }
            } else {
                System.out.println("\nОШИБКА ПРИ КОПИРОВАНИИ ФАЙЛА!");
                System.out.println(res.getErrorMessage());
            }
        };

        displayResult.accept(result);

        // Дополнительная информация при успешном копировании
        if (result.isSuccess()) {
            double speedMBps = (result.getTotalBytes() / 1024.0 / 1024.0) / ((endTime - startTime) / 1000.0);
            System.out.println("\n========================================");
            System.out.println("СТАТИСТИКА КОПИРОВАНИЯ");
            System.out.println("========================================");
            System.out.printf("Скорость копирования: %.2f MB/s\n", speedMBps);
            System.out.printf("Размер буфера: %d KB\n", 1024);
            System.out.printf("Всего скопировано байт: %d\n", result.getBytesCopied());
            System.out.printf("Контрольная сумма (CRC32): %d\n", result.getSourceChecksum());
            System.out.println("========================================");
        }
    }
}