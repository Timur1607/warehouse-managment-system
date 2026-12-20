package warehouse.model;

import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

/** Проверка управления связями класса {@link Company}. */
public class CompanyTest {

    private Company parent;
    private Contract child;

    /** Создаёт новые объекты перед каждой проверкой. */
    @Before
    public void setUp() {
        parent = new Company();
        child = new Contract();
    }

    /** Добавление объекта должно устанавливать двустороннюю связь. */
    @Test
    public void testAddContract() {
        parent.addContract(child);

        assertTrue(parent.getContracts().contains(child));
        assertSame(parent, child.getCompany());
    }

    /** Повторное добавление того же объекта не создаёт дубликат. */
    @Test
    public void testAddContractDuplicate() {
        parent.addContract(child);
        parent.addContract(child);

        assertEquals(1, parent.getContracts().size());
    }

    /** Удаление объекта должно разрывать связь с обеих сторон. */
    @Test
    public void testRemoveContract() {
        parent.addContract(child);
        parent.removeContract(child);

        assertFalse(parent.getContracts().contains(child));
        assertNull(child.getCompany());
    }
}
