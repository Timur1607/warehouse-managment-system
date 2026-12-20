package warehouse.service;
/**
 * Пользовательское исключение для ошибок
 * импорта и экспорта CSV/XML, а также формирования PDF/HTML.
 */
public class CargoFileException extends Exception {

    public CargoFileException(String message) {
        super(message);
    }

    public CargoFileException(String message, Throwable cause) {
        super(message, cause);
    }
}