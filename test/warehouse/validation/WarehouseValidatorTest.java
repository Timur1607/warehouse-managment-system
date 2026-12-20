package warehouse.validation;

import org.junit.Test;
import warehouse.model.*;
import java.time.LocalDate;
import java.util.List;
import static org.junit.Assert.*;

public class WarehouseValidatorTest {
    @Test public void validCompanyAndOptionalContacts() {
        Company c = new Company("  Компания  ", null, "", "");
        WarehouseValidator.validate(c);
        assertEquals("Компания", c.getName());
    }
    @Test public void invalidCompanyFields() {
        assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new Company(" ", "", "", "")));
        assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new Company("X", "", "abc", "")));
        assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new Company("X", "", "", "bad@")));
        assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new Company("x".repeat(256), "", "", "")));
    }
    @Test public void invalidDatesAndReferences() {
        LocalDate today = LocalDate.now();
        Company company = new Company(1,"X","","","");
        assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new Contract("D",today,today.minusDays(1),company)));
        assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new Contract("D",today,today,null)));
        assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new Rack("R",1,null)));
        assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new Cargo("C",1,1,null,null,null)));
    }
    @Test public void invalidNumbersAndType() {
        for (double d : new double[]{0,-1,Double.NaN,Double.POSITIVE_INFINITY}) {
            assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new StorageRoom("S",d)));
        }
        assertThrows(ValidationException.class, () -> WarehouseValidator.quantity(0));
        assertThrows(ValidationException.class, () -> WarehouseValidator.validate(new CargoType(" ","")));
    }
    @Test public void exactCapacityAndOverflow() {
        WarehouseValidator.fits(0.3,0.2,List.of(0.1),"Нет места");
        assertThrows(ValidationException.class, () -> WarehouseValidator.fits(0.3,0.21,List.of(0.1),"Нет места"));
    }
}
