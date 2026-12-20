package warehouse.model;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** Проверка управления связями класса {@link StorageRoom}. */
public class StorageRoomTest {

    private StorageRoom parent;
    private Rack child;

    /** Создаёт новые объекты перед каждой проверкой. */
    @Before
    public void setUp() {
        parent = new StorageRoom();
        child = new Rack();
    }

    /** Добавление объекта должно устанавливать двустороннюю связь. */
    @Test
    public void testAddRack() {
        parent.addRack(child);

        assertTrue(parent.getRacks().contains(child));
        assertSame(parent, child.getRoom());
    }

    /** Повторное добавление того же объекта не создаёт дубликат. */
    @Test
    public void testAddRackDuplicate() {
        parent.addRack(child);
        parent.addRack(child);

        assertEquals(1, parent.getRacks().size());
    }

    /** Удаление объекта должно разрывать связь с обеих сторон. */
    @Test
    public void testRemoveRack() {
        parent.addRack(child);
        parent.removeRack(child);

        assertFalse(parent.getRacks().contains(child));
        assertNull(child.getRoom());
    }
}
