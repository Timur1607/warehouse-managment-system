package warehouse.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import org.w3c.dom.Document;
import org.w3c.dom.Element;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

import javax.swing.table.DefaultTableModel;
import warehouse.validation.FileRowValidator;
import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.transform.OutputKeys;
import javax.xml.transform.Transformer;
import javax.xml.transform.TransformerException;
import javax.xml.transform.TransformerFactory;
import javax.xml.transform.dom.DOMSource;
import javax.xml.transform.stream.StreamResult;
import java.io.File;
import java.io.IOException;
/**
 * Сервис сохранения и загрузки в формате XML.
 */
public class CargoXmlService {
    /** DEBUG фиксирует начало файловой операции; INFO — успешную запись или загрузку и число строк. */
    private static final Logger log = LogManager.getLogger(CargoXmlService.class);


    /**
     * Сохраняет таблицу грузов в XML.
     * @throws CargoFileException при ошибке записи или проверке данных
     */
    public void save(DefaultTableModel model, File file)
            throws CargoFileException {
        log.debug("Экспорт XML: начало операции");
        FileRowValidator.table(model);

        try {
            DocumentBuilderFactory factory =
                    DocumentBuilderFactory.newInstance();

            DocumentBuilder builder =
                    factory.newDocumentBuilder();

            Document document = builder.newDocument();

            Element root = document.createElement("cargos");
            document.appendChild(root);

            for (int row = 0; row < model.getRowCount(); row++) {

                Element cargo = document.createElement("cargo");
                root.appendChild(cargo);

                for (int col = 0; col < model.getColumnCount(); col++) {
                    Element field = document.createElement(
                            "field");
                    field.setAttribute("index", String.valueOf(col));
                    field.setAttribute("name", model.getColumnName(col));
                    field.setTextContent(value(model, row, col));
                    cargo.appendChild(field);
                }
            }

            TransformerFactory transformerFactory =
                    TransformerFactory.newInstance();

            Transformer transformer =
                    transformerFactory.newTransformer();

            transformer.setOutputProperty(
                    OutputKeys.INDENT, "yes");
            transformer.setOutputProperty(
                    OutputKeys.ENCODING, "UTF-8");
            transformer.setOutputProperty(
                    "{http://xml.apache.org/xslt}indent-amount", "4");

            transformer.transform(
                    new DOMSource(document),
                    new StreamResult(file));

        } catch (ParserConfigurationException
                 | TransformerException | SecurityException e) {
            throw new CargoFileException("Ошибка сохранения XML", e);
        }
        log.info("Экспорт XML завершён: {} строк", model.getRowCount());
    }

    /**
     * Загружает таблицу грузов из XML.
     * @throws CargoFileException при ошибке чтения или проверке данных
     */
    public void load(DefaultTableModel model, File file)
            throws CargoFileException {
        log.debug("Импорт XML: начало операции");

        try {
            DocumentBuilderFactory factory =
                    DocumentBuilderFactory.newInstance();

            // Запрещаем внешние сущности XML
            factory.setFeature(
                    "http://apache.org/xml/features/disallow-doctype-decl",
                    true);
            factory.setFeature(
                    XMLConstants.FEATURE_SECURE_PROCESSING, true);
            factory.setXIncludeAware(false);
            factory.setExpandEntityReferences(false);

            DocumentBuilder builder =
                    factory.newDocumentBuilder();

            Document document = builder.parse(file);
            Element root = document.getDocumentElement();

            if (!"cargos".equals(root.getTagName())) {
                throw new CargoFileException("Неверная структура XML");
            }
            NodeList cargos = root.getChildNodes();

            java.util.List<Object[]> loadedRows =
                    new java.util.ArrayList<>();
            java.util.Set<Integer> ids = new java.util.HashSet<>();

            for (int i = 0; i < cargos.getLength(); i++) {
                Node node = cargos.item(i);

                if (!(node instanceof Element)) {
                    continue;
                }

                Element cargo = (Element) node;

                if (!"cargo".equals(cargo.getTagName())) {
                    throw new CargoFileException("Неизвестный элемент XML");
                }

                Object[] row = new Object[model.getColumnCount()];
                boolean[] found = new boolean[row.length];

                NodeList fields = cargo.getChildNodes();

                for (int j = 0; j < fields.getLength(); j++) {
                    Node fieldNode = fields.item(j);

                    if (!(fieldNode instanceof Element)) {
                        continue;
                    }

                    Element field = (Element) fieldNode;

                    if (!"field".equals(field.getTagName())) {
                        throw new CargoFileException("Неизвестное поле XML");
                    }

                    int index;
                    try {
                        index = Integer.parseInt(
                                field.getAttribute("index"));
                    } catch (NumberFormatException e) {
                        throw new CargoFileException(
                                "Некорректный индекс поля", e);
                    }

                    if (index < 0 || index >= row.length || found[index]) {
                        throw new CargoFileException(
                                "Повторяющийся или неверный индекс поля");
                    }

                    if (field.hasAttribute("name") && !model.getColumnName(index).equals(field.getAttribute("name"))) {
                        throw new CargoFileException("Неверное название поля XML: " + field.getAttribute("name"));
                    }
                    row[index] = field.getTextContent();
                    found[index] = true;
                }

                for (boolean present : found) {
                    if (!present) {
                        throw new CargoFileException(
                                "В XML отсутствуют обязательные поля");
                    }
                }

                row = FileRowValidator.row(row, loadedRows.size() + 1, ids);

                loadedRows.add(row);
            }

            // Меняем таблицу только после успешной проверки файла
            model.setRowCount(0);

            for (Object[] row : loadedRows) {
                model.addRow(row);
            }

        } catch (ParserConfigurationException | SAXException | IOException | SecurityException e) {
            throw new CargoFileException("Ошибка чтения XML", e);
        }
        log.info("Импорт XML завершён: {} строк", model.getRowCount());
    }

    private String value(DefaultTableModel model, int row, int col) {
        Object data = model.getValueAt(row, col);
        return data == null ? "" : data.toString();
    }
}
