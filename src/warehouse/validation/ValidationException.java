package warehouse.validation;

/** Нарушение правил ввода или бизнес-ограничений склада. */
public class ValidationException extends IllegalArgumentException {
    public ValidationException(String message) { super(message); }
}
