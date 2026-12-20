package warehouse;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import warehouse.ui.WarehouseFrame;
import warehouse.ui.WarehouseTheme;

import javax.swing.SwingUtilities;

/**
 * Главный класс приложения Warehouse.
 * Запускает графический интерфейс системы управления складом.
 */
public class Main {
    /** Протоколирует запуск приложения и ошибки инициализации. */
    private static final Logger log = LogManager.getLogger(Main.class);


    /**
     * Точка входа в приложение.
     *
     * @param args аргументы командной строки
     */
    public static void main(String[] args) {
        log.info("Запуск приложения Warehouse");
        log.debug("Версия Java: {}", System.getProperty("java.version"));
        SwingUtilities.invokeLater(() -> {
            try {
                WarehouseTheme.install(false);
                new WarehouseFrame().show();
            } catch (RuntimeException | LinkageError e) {
                log.error("Не удалось запустить графический интерфейс", e);
                throw e;
            }
        });
    }
}