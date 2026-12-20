package warehouse.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import javax.swing.table.DefaultTableModel;
import warehouse.validation.FileRowValidator;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Сервис для импорта и экспорта грузов в CSV.
 */
public class CargoFileService {
    /** DEBUG фиксирует начало файловой операции; INFO — успешную запись или загрузку и число строк. */
    private static final Logger log = LogManager.getLogger(CargoFileService.class);

    /**
     * Сохраняет данные таблицы в CSV-файл.
     *
     * @param model модель таблицы
     * @param file файл для сохранения
     * @throws CargoFileException при ошибке сохранения
     */
    public void save(DefaultTableModel model, File file)
            throws CargoFileException {
        log.debug("Экспорт CSV: начало операции");

        FileRowValidator.table(model);
        try (BufferedWriter writer = new BufferedWriter(
                new OutputStreamWriter(
                        new FileOutputStream(file),
                        StandardCharsets.UTF_8))) {

            writer.write('\uFEFF');


            for (int col = 0; col < model.getColumnCount(); col++) {
                if (col > 0) {
                    writer.write(";");
                }

                writer.write(escape(model.getColumnName(col)));
            }

            writer.newLine();


            for (int row = 0; row < model.getRowCount(); row++) {

                for (int col = 0; col < model.getColumnCount(); col++) {
                    if (col > 0) {
                        writer.write(";");
                    }

                    Object value = model.getValueAt(row, col);

                    writer.write(
                            escape(value == null
                                    ? ""
                                    : value.toString()));
                }

                writer.newLine();
            }

        } catch (IOException e) {
            throw new CargoFileException(
                    "Ошибка сохранения CSV-файла: "
                            + e.getMessage(), e);
        }
        log.info("Экспорт CSV завершён: {} строк", model.getRowCount());
    }

    /**
     * Загружает данные из CSV-файла в таблицу.
     *
     * @param model модель таблицы
     * @param file CSV-файл
     * @throws CargoFileException при ошибке загрузки
     */
    public void load(DefaultTableModel model, File file)
            throws CargoFileException {
        log.debug("Импорт CSV: начало операции");

        List<Object[]> loadedRows = new ArrayList<>();
        java.util.Set<Integer> ids = new java.util.HashSet<>();

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(
                        new FileInputStream(file),
                        StandardCharsets.UTF_8))) {

            String header = reader.readLine();

            if (header == null) {
                throw new CargoFileException(
                        "CSV-файл пустой");
            }

            if (header.startsWith("\uFEFF")) {
                header = header.substring(1);
            }

            List<String> headers = parse(header);

            if (headers.size() != model.getColumnCount()) {
                throw new CargoFileException(
                        "Количество столбцов CSV не совпадает "
                                + "с таблицей");
            }

            for (int col = 0; col < headers.size(); col++) {
                if (!headers.get(col).equals(
                        model.getColumnName(col))) {

                    throw new CargoFileException(
                            "Неверный заголовок столбца: "
                                    + headers.get(col));
                }
            }

            String line;
            int lineNumber = 1;

            while ((line = reader.readLine()) != null) {
                lineNumber++;

                if (line.trim().isEmpty()) {
                    continue;
                }

                List<String> values = parse(line);

                if (values.size() != model.getColumnCount()) {
                    throw new CargoFileException(
                            "Неверное количество полей в строке "
                                    + lineNumber);
                }

                Object[] row = new Object[values.size()];

                for (int col = 0; col < values.size(); col++) {
                    row[col] = values.get(col);
                }

                row = FileRowValidator.row(row, lineNumber, ids);

                loadedRows.add(row);
            }

        } catch (IOException e) {
            throw new CargoFileException(
                    "Ошибка чтения CSV-файла: "
                            + e.getMessage(), e);
        }

        model.setRowCount(0);

        for (Object[] row : loadedRows) {
            model.addRow(row);
        }
        log.info("Импорт CSV завершён: {} строк", model.getRowCount());
    }

    /**
     * Экранирует специальные символы CSV.
     */
    private String escape(String value) {

        if (value.contains(";")
                || value.contains("\"")
                || value.contains("\n")
                || value.contains("\r")) {

            return "\"" + value.replace("\"", "\"\"") + "\"";
        }

        return value;
    }

    /**
     * Разделяет CSV-строку на значения с учётом кавычек.
     */
    private List<String> parse(String line)
            throws CargoFileException {

        List<String> result = new ArrayList<>();
        StringBuilder current = new StringBuilder();

        boolean inQuotes = false;
        boolean quotedField = false;
        boolean afterQuote = false;

        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);

            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < line.length()
                            && line.charAt(i + 1) == '"') {

                        current.append('"');
                        i++;

                    } else {
                        inQuotes = false;
                        afterQuote = true;
                    }
                } else {
                    current.append(c);
                }

            } else if (afterQuote) {
                if (c == ';') {
                    result.add(current.toString());
                    current.setLength(0);
                    afterQuote = false;
                    quotedField = false;
                } else {
                    throw new CargoFileException(
                            "Некорректный формат CSV: символ после кавычек");
                }

            } else if (c == ';') {
                result.add(current.toString());
                current.setLength(0);
                quotedField = false;

            } else if (c == '"' && current.length() == 0
                    && !quotedField) {

                inQuotes = true;
                quotedField = true;

            } else if (c == '"') {
                throw new CargoFileException(
                        "Некорректные кавычки в CSV");

            } else {
                current.append(c);
            }
        }

        if (inQuotes) {
            throw new CargoFileException(
                    "Незакрытые кавычки в CSV");
        }

        result.add(current.toString());

        return result;
    }
}
