package warehouse.model;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** Проверка управления связями класса {@link Contract}. */
public class ContractTest {

    private Contract parent;
    private Cargo child;

    /** Создаёт новые объекты перед каждой проверкой. */
    @Before
    public void setUp() {
        parent = new Contract();
        child = new Cargo();
    }

    /** Добавление объекта должно устанавливать двустороннюю связь. */
    @Test
    public void testAddCargo() {
        parent.addCargo(child);

        assertTrue(parent.getCargos().contains(child));
        assertSame(parent, child.getContract());
    }

    /** Повторное добавление того же объекта не создаёт дубликат. */
    @Test
    public void testAddCargoDuplicate() {
        parent.addCargo(child);
        parent.addCargo(child);

        assertEquals(1, parent.getCargos().size());
    }

    /** Удаление объекта должно разрывать связь с обеих сторон. */
    @Test
    public void testRemoveCargo() {
        parent.addCargo(child);
        parent.removeCargo(child);

        assertFalse(parent.getCargos().contains(child));
        assertNull(child.getContract());
    }
}
