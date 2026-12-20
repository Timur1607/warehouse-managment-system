package warehouse.validation;

import org.junit.*;
import org.junit.rules.TemporaryFolder;
import warehouse.service.*;
import javax.swing.table.DefaultTableModel;
import java.nio.file.Files;
import static org.junit.Assert.*;

public class FileValidationTest {
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private DefaultTableModel sample() {
        DefaultTableModel m = new DefaultTableModel(new String[]{"ID","Название","Тип","Количество","Объем","Склад","Стеллаж","Договор"},0);
        m.addRow(new Object[]{1,"Груз","Тип",1,1.0,"Склад","R1","D1"}); return m;
    }
    @Test public void csvRejectsNegativeAndDuplicateWithoutReplacingTable() throws Exception {
        var file=folder.newFile("invalid.csv"); var m=sample();
        String header="ID;Название;Тип;Количество;Объем;Склад;Стеллаж;Договор\n";
        for(String rows : new String[]{"2;X;T;-1;1;S;R;D\n", "2;X;T;1;NaN;S;R;D\n", "2;X;T;1;1;S;R;D\n2;Y;T;1;1;S;R;D\n"}) {
            Files.writeString(file.toPath(),header+rows);
            assertThrows(CargoFileException.class,()->new CargoFileService().load(m,file));
            assertEquals(1,m.getRowCount()); assertEquals("Груз",m.getValueAt(0,1));
        }
    }
    @Test public void xmlRejectsInvalidVolumeWithoutReplacingTable() throws Exception {
        var file=folder.newFile("invalid.xml"); var m=sample(); new CargoXmlService().save(m,file);
        String xml=Files.readString(file.toPath()).replace(">1.0</field>",">Infinity</field>"); Files.writeString(file.toPath(),xml);
        assertThrows(CargoFileException.class,()->new CargoXmlService().load(m,file)); assertEquals(1.0,m.getValueAt(0,4));
    }
    @Test public void exportsRejectInvalidData() throws Exception {
        var m=sample(); m.setValueAt(" ",0,1);
        var csv=folder.newFile("bad.csv"); var xml=folder.newFile("bad.xml");
        assertThrows(CargoFileException.class,()->new CargoFileService().save(m,csv));
        assertThrows(CargoFileException.class,()->new CargoXmlService().save(m,xml));
        assertEquals(0,csv.length()); assertEquals(0,xml.length());
    }
}
