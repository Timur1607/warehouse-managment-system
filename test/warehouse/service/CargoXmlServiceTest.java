package warehouse.service;

import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import javax.swing.table.DefaultTableModel;
import java.io.File;
import java.nio.file.Files;

import static org.junit.Assert.*;

/** Проверка сохранения, загрузки и обработки ошибок XML. */
public class CargoXmlServiceTest {

    @Rule
    public TemporaryFolder folder = new TemporaryFolder();

    private CargoXmlService service;
    private DefaultTableModel model;

    /** Подготавливает тестовые данные без подключения к базе. */
    @Before
    public void setUp() {
        service = new CargoXmlService();
        model = new DefaultTableModel(new String[]{
                "ID", "Название", "Тип", "Количество", "Объем",
                "Склад", "Стеллаж", "Договор"}, 0);
        model.addRow(new Object[]{1, "Кабель & <адаптер>", "Электроника",
                10, 2.5, "Склад 1", "А-01", "Д-01"});
    }

    /** Проверяет структуру XML и экранирование специальных символов. */
    @Test
    public void testSave() throws Exception {
        File file = folder.newFile("cargos.xml");
        service.save(model, file);

        String xml = Files.readString(file.toPath());
        assertTrue(xml.contains("<cargos>"));
        assertTrue(xml.contains("Кабель &amp; &lt;адаптер&gt;"));
    }

    /** Проверяет сохранение значений и типов полей при загрузке XML. */
    @Test
    public void testLoad() throws Exception {
        File file = folder.newFile("cargos.xml");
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

    /** Отсутствующий XML должен вызывать собственное исключение. */
    @Test(expected = CargoFileException.class)
    public void testLoadMissingFile() throws CargoFileException {
        service.load(model, new File(folder.getRoot(), "missing.xml"));
    }

    /** Некорректное количество груза должно вызывать исключение при записи. */
    @Test(expected = CargoFileException.class)
    public void testSaveInvalidNumber() throws Exception {
        File file = folder.newFile("invalid.xml");
        model.setValueAt("ошибка", 0, 3);
        service.save(model, file);
    }

    /** XML с неполными данными не должен заменять исходную таблицу. */
    @Test
    public void testLoadIncompleteFields() throws Exception {
        File file = folder.newFile("invalid.xml");
        Files.writeString(file.toPath(),
                "<cargos><cargo><field index=\"0\">2</field></cargo></cargos>");
        try {
            service.load(model, file);
            fail("Ожидалось CargoFileException");
        } catch (CargoFileException e) {
            assertEquals(1, model.getRowCount());
            assertEquals(1, model.getValueAt(0, 0));
        }
    }

    /** Некорректная структура XML должна вызывать собственное исключение. */
    @Test(expected = CargoFileException.class)
    public void testLoadWrongRoot() throws Exception {
        File file = folder.newFile("wrong.xml");
        Files.writeString(file.toPath(), "<warehouse/>");
        service.load(model, file);
    }
}
