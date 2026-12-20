package warehouse.service;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.swing.table.DefaultTableModel;
import java.io.File;
import java.nio.file.Files;

import static org.junit.Assert.*;

/** Проверка сохранения, загрузки и обработки ошибок CSV. */
public class CargoFileServiceTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private CargoFileService service;
    private DefaultTableModel model;

    /** Подготавливает тестовые данные без подключения к базе. */
    @Before
    public void setUp() {
        service = new CargoFileService();
        model = new DefaultTableModel(new String[]{
                "ID", "Название", "Тип", "Количество", "Объем",
                "Склад", "Стеллаж", "Договор"}, 0);
        model.addRow(new Object[]{1, "Ноутбук; \"Pro\"", "Электроника",
                10, 2.5, "Склад 1", "А-01", "Д-01"});
    }

    /** Проверяет запись заголовков и экранирование кавычек. */
    @Test
    public void testSave() throws Exception {
        File file = folder.newFile("cargos.csv");
        service.save(model, file);

        String csv = Files.readString(file.toPath());
        assertTrue(csv.contains("ID;Название;Тип;Количество;Объем;Склад;Стеллаж;Договор"));
        assertTrue(csv.contains("\"Ноутбук; \"\"Pro\"\"\""));
    }

    /** Проверяет чтение всех полей, в том числе чисел и спецсимволов. */
    @Test
    public void testLoad() throws Exception {
        File file = folder.newFile("cargos.csv");
        service.save(model, file);
        DefaultTableModel loaded = new DefaultTableModel(
                new String[]{"ID", "Название", "Тип", "Количество", "Объем",
                        "Склад", "Стеллаж", "Договор"}, 0);
        service.load(loaded, file);

        assertEquals(1, loaded.getRowCount());
        for (int col = 0; col < model.getColumnCount(); col++) {
            assertEquals(model.getValueAt(0, col), loaded.getValueAt(0, col));
        }
    }

    /** Отсутствующий CSV должен вызывать собственное исключение. */
    @Test(expected = CargoFileException.class)
    public void testLoadMissingFile() throws CargoFileException {
        service.load(model, new File(folder.getRoot(), "missing.csv"));
    }

    /** Запись в каталог вместо файла должна завершаться исключением. */
    @Test(expected = CargoFileException.class)
    public void testSaveInvalidPath() throws Exception {
        service.save(model, folder.newFolder("directory"));
    }

    /** Некорректное число не должно приводить к потере данных таблицы. */
    @Test
    public void testLoadInvalidNumber() throws Exception {
        File file = folder.newFile("invalid.csv");
        Files.writeString(file.toPath(),
                "ID;Название;Тип;Количество;Объем;Склад;Стеллаж;Договор\n"
                + "2;Кабель;Электроника;ошибка;1.5;Склад;А-01;Д-01\n");
        try {
            service.load(model, file);
            fail("Ожидалось CargoFileException");
        } catch (CargoFileException e) {
            assertTrue(e.getCause() instanceof NumberFormatException);
            assertEquals(1, model.getRowCount());
            assertEquals(1, model.getValueAt(0, 0));
        }
    }
}
