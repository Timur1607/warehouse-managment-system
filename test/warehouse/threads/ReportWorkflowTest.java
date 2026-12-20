package warehouse.threads;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import warehouse.service.CargoFileException;
import warehouse.service.CargoXmlService;

import javax.swing.table.DefaultTableModel;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.Assert.*;

/** Проверки автоматической цепочки, порядка этапов и сохранности данных. */
public class ReportWorkflowTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();

    private static DefaultTableModel sample() {
        DefaultTableModel model = new DefaultTableModel(new String[]{"ID", "Название", "Тип", "Количество",
                "Объем", "Склад", "Стеллаж", "Договор"}, 0);
        model.addRow(new Object[]{1, " Кабель  медный ", "Электроника", 10, 2.5, "Склад 1", "А-01", "Д-01"});
        return model;
    }

    private static class Observer implements ReportWorkflow.Listener {
        final CountDownLatch complete = new CountDownLatch(1);
        volatile DefaultTableModel loaded, edited;
        volatile ReportWorkflow.Result result;
        volatile Throwable error;
        volatile String loader, editor, reporter;
        @Override public void onStage(int stage, String status) {
            String name = Thread.currentThread().getName();
            if (stage == 1) loader = name;
            if (stage == 2) editor = name;
            if (stage == 3) reporter = name;
        }
        @Override public void onLoaded(DefaultTableModel model) throws Exception { loaded = model; }
        @Override public void onEdited(DefaultTableModel model) throws Exception { edited = model; }
        @Override public void onSuccess(ReportWorkflow.Result result) { this.result = result; complete.countDown(); }
        @Override public void onFailure(Throwable error) { this.error = error; complete.countDown(); }
    }

    /** Тестовый HTML-генератор читает настоящий edited.xml, не подменяя работу потоков. */
    private static void testHtml(File xml, File html) throws CargoFileException {
        DefaultTableModel data = sample();
        new CargoXmlService().load(data, xml);
        try {
            Files.writeString(html.toPath(), "<html>" + data.getValueAt(0, 1) + "; количество: " + data.getValueAt(0, 3) + "</html>");
        } catch (IOException e) { throw new CargoFileException("Ошибка тестового HTML", e); }
    }

    private static void await(ReportWorkflow workflow, Observer observer) throws Exception {
        assertTrue(observer.complete.await(5, TimeUnit.SECONDS));
        assertTrue(workflow.awaitTermination(1000));
    }

    @Test(timeout = 10000)
    public void testOrderAndEditedData() throws Exception {
        Path output = folder.getRoot().toPath();
        CountDownLatch formStarted = new CountDownLatch(1);
        CountDownLatch allowForm = new CountDownLatch(1);
        CountDownLatch editStarted = new CountDownLatch(1);
        CountDownLatch allowEdited = new CountDownLatch(1);
        Observer observer = new Observer() {
            @Override public void onLoaded(DefaultTableModel model) throws Exception {
                super.onLoaded(model); formStarted.countDown();
                if (!allowForm.await(4, TimeUnit.SECONDS)) throw new IOException("Тайм-аут экранной формы");
            }
            @Override public void onEdited(DefaultTableModel model) throws Exception {
                super.onEdited(model); editStarted.countDown();
                if (!allowEdited.await(4, TimeUnit.SECONDS)) throw new IOException("Тайм-аут формы правок");
            }
        };
        DefaultTableModel input = sample();
        AtomicInteger generated = new AtomicInteger();
        ReportWorkflow workflow = new ReportWorkflow(input, output, observer, (xml, html) -> {
            generated.incrementAndGet(); testHtml(xml, html);
        });
        // В рабочем приложении снимок создаётся из EDT: более позднее изменение таблицы не влияет на отчёт.
        input.setValueAt(99, 0, 3);
        workflow.start();
        try {
            assertTrue(formStarted.await(3, TimeUnit.SECONDS));
            assertTrue(Files.isRegularFile(output.resolve("original.xml")));
            assertFalse(Files.exists(output.resolve("edited.xml")));
            assertFalse(Files.exists(output.resolve("report.html")));
            assertFalse(editStarted.await(150, TimeUnit.MILLISECONDS));
            assertEquals(0, generated.get());
            allowForm.countDown();
            assertTrue(editStarted.await(3, TimeUnit.SECONDS));
            assertTrue(Files.isRegularFile(output.resolve("edited.xml")));
            assertFalse(Files.exists(output.resolve("report.html")));
            assertEquals(0, generated.get());
            allowEdited.countDown();
            await(workflow, observer);
            assertNull(observer.error);
            assertEquals("XML-Loader", observer.loader);
            assertEquals("XML-Editor", observer.editor);
            assertEquals("HTML-Reporter", observer.reporter);
            assertEquals(1, generated.get());
            assertEquals(3, folder.getRoot().list().length);
            DefaultTableModel original = sample(), edited = sample();
            new CargoXmlService().load(original, observer.result.original().toFile());
            new CargoXmlService().load(edited, observer.result.edited().toFile());
            assertEquals(" Кабель  медный ", original.getValueAt(0, 1));
            assertEquals("КАБЕЛЬ МЕДНЫЙ", edited.getValueAt(0, 1));
            assertEquals(" Кабель  медный ", input.getValueAt(0, 1));
            assertEquals(99, input.getValueAt(0, 3));
            for (int col = 0; col < original.getColumnCount(); col++) {
                if (col != 1) assertEquals(original.getValueAt(0, col), edited.getValueAt(0, col));
            }
            assertEquals(10, edited.getValueAt(0, 3));
            assertTrue(Files.readString(observer.result.html()).contains("КАБЕЛЬ МЕДНЫЙ; количество: 10"));
        } finally { allowForm.countDown(); allowEdited.countDown(); }
    }

    @Test(timeout = 10000)
    public void testInvalidInputStopsAllThreads() throws Exception {
        DefaultTableModel input = sample();
        input.setValueAt("ошибка", 0, 3);
        Observer observer = new Observer();
        ReportWorkflow workflow = new ReportWorkflow(input, folder.getRoot().toPath(), observer, ReportWorkflowTest::testHtml);
        workflow.start(); await(workflow, observer);
        assertTrue(observer.error instanceof CargoFileException);
        assertNull(observer.result);
        assertEquals(0, folder.getRoot().list().length);
    }

    @Test(timeout = 10000)
    public void testMissingDirectoryStopsAllThreads() throws Exception {
        Observer observer = new Observer();
        ReportWorkflow workflow = new ReportWorkflow(sample(), folder.getRoot().toPath().resolve("absent"), observer, ReportWorkflowTest::testHtml);
        workflow.start(); await(workflow, observer);
        assertTrue(observer.error instanceof IOException);
        assertNull(observer.result);
        assertEquals(0, folder.getRoot().list().length);
    }

    @Test(timeout = 10000)
    public void testReportFailureStopsAllThreads() throws Exception {
        Observer observer = new Observer();
        ReportWorkflow workflow = new ReportWorkflow(sample(), folder.getRoot().toPath(), observer, (xml, html) -> {
            throw new CargoFileException("Ошибка генерации");
        });
        workflow.start(); await(workflow, observer);
        assertEquals("Ошибка генерации", observer.error.getMessage());
        assertNull(observer.result);
        assertTrue(Files.isRegularFile(folder.getRoot().toPath().resolve("original.xml")));
        assertTrue(Files.isRegularFile(folder.getRoot().toPath().resolve("edited.xml")));
        assertFalse(Files.exists(folder.getRoot().toPath().resolve("report.html")));
    }

    @Test(timeout = 10000)
    public void testRepeatDoesNotOverwrite() throws Exception {
        Path output = folder.getRoot().toPath();
        Observer first = new Observer();
        ReportWorkflow one = new ReportWorkflow(sample(), output, first, ReportWorkflowTest::testHtml);
        one.start(); await(one, first);
        assertNull(first.error);
        String oldXml = Files.readString(first.result.original());
        String oldHtml = Files.readString(first.result.html());
        Observer second = new Observer();
        DefaultTableModel input = sample(); input.setValueAt("Ноутбук", 0, 1);
        ReportWorkflow two = new ReportWorkflow(input, output, second, ReportWorkflowTest::testHtml);
        two.start(); await(two, second);
        assertNull(second.error);
        assertEquals("original-2.xml", second.result.original().getFileName().toString());
        assertEquals("edited-2.xml", second.result.edited().getFileName().toString());
        assertEquals("report-2.html", second.result.html().getFileName().toString());
        assertEquals(oldXml, Files.readString(first.result.original()));
        assertEquals(oldHtml, Files.readString(first.result.html()));
        assertEquals(6, folder.getRoot().list().length);
    }

    @Test(timeout = 10000)
    public void testFailedScreenFormPreventsEditAndReport() throws Exception {
        Observer observer = new Observer() {
            @Override public void onLoaded(DefaultTableModel model) throws Exception {
                throw new IOException("Ошибка экранной формы");
            }
        };
        AtomicInteger generated = new AtomicInteger();
        ReportWorkflow workflow = new ReportWorkflow(sample(), folder.getRoot().toPath(), observer, (xml, html) -> generated.incrementAndGet());
        workflow.start(); await(workflow, observer);
        assertEquals("Ошибка экранной формы", observer.error.getMessage());
        assertEquals(0, generated.get());
        assertNull(observer.edited);
        assertEquals(1, folder.getRoot().list().length);
    }
}
