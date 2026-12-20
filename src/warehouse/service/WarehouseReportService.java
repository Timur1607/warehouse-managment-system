package warehouse.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import net.sf.jasperreports.engine.JRException;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperExportManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRXmlDataSource;
import net.sf.jasperreports.engine.export.HtmlExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleHtmlExporterOutput;

import javax.swing.table.DefaultTableModel;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;

/**
 * Лабораторная работа №7. Построение PDF- и HTML-отчётов из XML-файла
 * с помощью двух самостоятельных шаблонов JasperReports (.jrxml).
 *
 * <p>Для PDF используется табличный отчёт, для HTML — карточки грузов.
 * XML формируется существующим {@link CargoXmlService}, так что отчет
 * отражает текущую таблицу приложения, в том числе загруженные из XML данные.
 */
public class WarehouseReportService {
    /** DEBUG фиксирует выбор шаблона и подготовку XML; INFO — завершение формирования отчёта. */
    private static final Logger log = LogManager.getLogger(WarehouseReportService.class);

    private static final String XPATH = "/cargos/cargo";
    private static final String PDF_TEMPLATE = "/reports/warehouse_pdf.jrxml";
    private static final String HTML_TEMPLATE = "/reports/warehouse_html.jrxml";

    private final CargoXmlService xmlService = new CargoXmlService();

    /**
     * Сохраняет текущую модель таблицы во временный XML-файл и
     * генерирует табличный PDF-отчёт.
     *
     * @param model отображаемая таблица грузов
     * @param target итоговый PDF-файл
     * @throws CargoFileException при ошибке записи XML или создания отчёта
     */
    public void exportPdf(DefaultTableModel model, File target) throws CargoFileException {
        exportTable(model, target, PDF_TEMPLATE, true);
    }

    /**
     * Сохраняет текущую модель таблицы во временный XML-файл и
     * генерирует HTML-отчёт в виде карточек грузов.
     *
     * @param model отображаемая таблица грузов
     * @param target итоговый HTML-файл
     * @throws CargoFileException при ошибке записи XML или создания отчёта
     */
    public void exportHtml(DefaultTableModel model, File target) throws CargoFileException {
        exportTable(model, target, HTML_TEMPLATE, false);
    }

    private void exportTable(DefaultTableModel model, File target,
                             String template, boolean pdf) throws CargoFileException {
        log.debug("Подготовка временного XML для {}", pdf ? "PDF" : "HTML");
        if (model == null || target == null) {
            throw new CargoFileException("Таблица и файл отчёта должны быть заданы");
        }
        if (model.getColumnCount() != 8) {
            throw new CargoFileException("Для отчёта ожидается 8 столбцов таблицы грузов");
        }
        try {
            Path temporaryXml = Files.createTempFile("warehouse-report-", ".xml");
            CargoFileException failure = null;
            try {
                xmlService.save(model, temporaryXml.toFile());
                generateFromXml(temporaryXml.toFile(), target, template, pdf);
            } catch (CargoFileException e) {
                failure = e;
                throw e;
            } finally {
                try {
                    Files.deleteIfExists(temporaryXml);
                } catch (IOException | SecurityException e) {
                    // Ошибка удаления не должна скрывать исходную ошибку отчёта.
                    if (failure != null) {
                        failure.addSuppressed(e);
                    } else {
                        throw new CargoFileException("Не удалось удалить временный XML", e);
                    }
                }
            }
        } catch (IOException | SecurityException e) {
            throw new CargoFileException("Не удалось создать временный XML", e);
        }
    }

    /**
     * Строит отчёт непосредственно по XML-файлу предыдущей лабораторной.
     * Данные выбираются XPath-запросом {@code /cargos/cargo}, а поля
     * вычисляются XPath-выражениями, заданными в JRXML.
     *
     * @param xmlFile входной XML-файл, созданный CargoXmlService
     * @param target файл назначения PDF или HTML
     * @param pdf true — PDF, false — HTML
     * @throws CargoFileException ошибка чтения XML, компиляции шаблона или экспорта
     */
    public void exportFromXml(File xmlFile, File target, boolean pdf) throws CargoFileException {
        generateFromXml(xmlFile, target, pdf ? PDF_TEMPLATE : HTML_TEMPLATE, pdf);
    }

    private void generateFromXml(File xmlFile, File target,
                                 String template, boolean pdf) throws CargoFileException {
        if (xmlFile == null || !xmlFile.isFile() || target == null) {
            throw new CargoFileException("Не найден исходный XML-файл или файл назначения");
        }
        // Библиотека JasperReports работает с XML из ЛР6 через JRXmlDataSource.
        try (InputStream templateStream = getClass().getResourceAsStream(template)) {
            if (templateStream == null) {
                throw new CargoFileException("Не найден шаблон отчёта: " + template);
            }
            log.debug("Компиляция шаблона {}", template);
            JasperReport report = JasperCompileManager.compileReport(templateStream);
            JRXmlDataSource dataSource = new JRXmlDataSource(xmlFile, XPATH);
            JasperPrint print = JasperFillManager.fillReport(report, new HashMap<>(), dataSource);

            if (pdf) {
                JasperExportManager.exportReportToPdfFile(print, target.getAbsolutePath());
            } else {
                HtmlExporter exporter = new HtmlExporter();
                exporter.setExporterInput(new SimpleExporterInput(print));
                exporter.setExporterOutput(new SimpleHtmlExporterOutput(target, "UTF-8"));
                exporter.exportReport();
            }
        } catch (JRException | IOException | RuntimeException e) {
            throw new CargoFileException("Не удалось сформировать " + (pdf ? "PDF" : "HTML")
                    + "-отчёт: " + e.getMessage(), e);
        }
        log.info("Отчёт {} сформирован", pdf ? "PDF" : "HTML");
    }
}
