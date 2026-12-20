package warehouse.validation;

import javax.swing.table.DefaultTableModel;
import java.util.HashSet;
import java.util.Set;
import warehouse.service.CargoFileException;

/** Проверки файлового режима: без запросов к MySQL и без изменения исходной таблицы. */
public final class FileRowValidator {
    private FileRowValidator() {}

    public static Object[] row(Object[] values, int line, Set<Integer> ids) throws CargoFileException {
        try {
            WarehouseValidator.require(values.length == 8, "Ожидается 8 столбцов груза.");
            Object[] result = values.clone();
            int id = Integer.parseInt(string(values[0]).strip());
            int quantity = Integer.parseInt(string(values[3]).strip());
            double volume = Double.parseDouble(string(values[4]).strip().replace(',', '.'));
            WarehouseValidator.require(id > 0, "ID должен быть положительным.");
            WarehouseValidator.quantity(quantity);
            WarehouseValidator.positive(volume, "Объём груза");
            String[] names = {"ID", "Название груза", "Тип груза", "Количество", "Объём", "Склад", "Стеллаж", "Договор"};
            for (int col : new int[]{1, 2, 5, 6, 7}) WarehouseValidator.text(string(values[col]), names[col], true);
            WarehouseValidator.require(ids.add(id), "Повторяющийся ID: " + id);
            result[0] = id; result[3] = quantity; result[4] = volume;
            return result;
        } catch (IllegalArgumentException e) {
            String message = e instanceof NumberFormatException ? "Некорректное целое или вещественное число." : e.getMessage();
            throw new CargoFileException("Строка " + line + ": " + message, e);
        }
    }

    public static void table(DefaultTableModel model) throws CargoFileException {
        Set<Integer> ids = new HashSet<>();
        for (int r = 0; r < model.getRowCount(); r++) {
            Object[] values = new Object[model.getColumnCount()];
            for (int c = 0; c < values.length; c++) values[c] = model.getValueAt(r, c);
            row(values, r + 1, ids);
        }
    }

    private static String string(Object value) { return value == null ? "" : value.toString(); }
}
