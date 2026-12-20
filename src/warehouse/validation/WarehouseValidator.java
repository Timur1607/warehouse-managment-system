package warehouse.validation;

import warehouse.model.*;
import java.time.LocalDate;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Locale;

/** Общие правила, независимые от Swing и подключения к базе. */
public final class WarehouseValidator {
    private WarehouseValidator() {}

    public static void require(boolean valid, String message) {
        if (!valid) throw new ValidationException(message);
    }

    public static String text(String value, String field, boolean required) {
        String raw = value == null ? "" : value;
        require(raw.codePoints().noneMatch(Character::isISOControl), field + ": недопустимые управляющие символы или переносы строк.");
        String clean = raw.strip();
        require(!required || !clean.isBlank(), field + ": заполните поле.");
        require(clean.codePointCount(0, clean.length()) <= 255, field + ": максимум 255 символов.");
        return clean;
    }

    public static void positive(double value, String field) {
        require(Double.isFinite(value) && value > 0, field + ": укажите положительное конечное число.");
    }

    public static void quantity(int value) {
        require(value > 0, "Количество должно быть положительным целым числом.");
    }

    public static void date(LocalDate value, String field) {
        require(value != null, field + ": укажите дату.");
        require(value.getYear() >= 1000 && value.getYear() <= 9999, field + ": допустимы годы 1000–9999.");
    }

    public static void validate(Object entity) {
        require(entity != null, "Запись не задана.");
        if (entity instanceof Company c) {
            c.setName(text(c.getName(), "Название компании", true));
            c.setAddress(text(c.getAddress(), "Адрес", false));
            String phone = text(c.getPhone(), "Телефон", false);
            String digits = phone.replaceAll("[^0-9]", "");
            require(phone.isEmpty() || (phone.matches("\\+?[0-9() .-]+") && digits.length() >= 5 && digits.length() <= 15), "Телефон: введите от 5 до 15 цифр, допустимы +, пробелы, скобки и дефисы.");
            c.setPhone(phone);
            String email = text(c.getEmail(), "Email", false);
            require(email.isEmpty() || email.matches("[^\\s@]+@[^\\s@.]+(?:\\.[^\\s@.]+)+"), "Проверьте адрес электронной почты.");
            c.setEmail(email);
        } else if (entity instanceof Contract c) {
            c.setNumber(text(c.getNumber(), "Номер договора", true));
            date(c.getStartDate(), "Дата начала"); date(c.getEndDate(), "Дата окончания");
            require(!c.getEndDate().isBefore(c.getStartDate()), "Дата окончания не может быть раньше даты начала.");
            require(c.getCompany() != null && c.getCompany().getId() > 0, "Выберите существующую компанию.");
        } else if (entity instanceof StorageRoom r) {
            r.setName(text(r.getName(), "Название склада", true)); positive(r.getCapacity(), "Вместимость склада");
        } else if (entity instanceof Rack r) {
            r.setNumber(text(r.getNumber(), "Номер стеллажа", true)); positive(r.getCapacity(), "Вместимость стеллажа");
            require(r.getRoom() != null && r.getRoom().getId() > 0, "Выберите существующий склад.");
        } else if (entity instanceof CargoType t) {
            t.setName(text(t.getName(), "Название типа груза", true));
            String description = t.getDescription() == null ? "" : t.getDescription().strip();
            require(description.codePointCount(0, description.length()) <= 255, "Описание: максимум 255 символов.");
            require(description.codePoints().noneMatch(c -> Character.isISOControl(c) && c != '\n' && c != '\r' && c != '\t'), "Описание содержит недопустимые символы.");
            t.setDescription(description);
        } else if (entity instanceof Cargo c) {
            c.setName(text(c.getName(), "Название груза", true)); quantity(c.getQuantity()); positive(c.getVolume(), "Объём груза");
            require(c.getType() != null && c.getType().getId() > 0, "Выберите существующий тип груза.");
            require(c.getRack() != null && c.getRack().getId() > 0, "Выберите существующий стеллаж.");
            require(c.getContract() != null && c.getContract().getId() > 0, "Выберите существующий договор.");
        }
    }

    public static boolean sameName(String a, String b) {
        return a != null && b != null && a.strip().toLowerCase(Locale.ROOT).equals(b.strip().toLowerCase(Locale.ROOT));
    }

    /** Десятичная арифметика без ошибки сравнения 0.1 + 0.2 > 0.3. */
    public static void fits(double capacity, double proposed, Collection<Double> occupied, String message) {
        positive(capacity, "Вместимость");
        require(Double.isFinite(proposed) && proposed >= 0, "Некорректный объём.");
        BigDecimal sum = BigDecimal.valueOf(proposed);
        for (double value : occupied) {
            require(Double.isFinite(value) && value >= 0, "В базе есть некорректные объёмы или вместимости. Исправьте их.");
            sum = sum.add(BigDecimal.valueOf(value));
        }
        require(sum.compareTo(BigDecimal.valueOf(capacity)) <= 0, message);
    }
}
