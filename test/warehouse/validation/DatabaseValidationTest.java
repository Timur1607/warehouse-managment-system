package warehouse.validation;

import org.hibernate.Session;
import org.hibernate.SessionFactory;
import org.hibernate.cfg.Configuration;
import org.junit.*;
import warehouse.model.*;
import warehouse.service.WarehouseService;
import java.time.LocalDate;
import java.util.List;
import static org.junit.Assert.*;

/** Интеграционные тесты Hibernate/HQL на H2; рабочая MySQL не используется. */
public class DatabaseValidationTest {
    private SessionFactory factory;
    private Session session;
    private StorageRoom a,b;
    private Rack ra,rb;
    private CargoType electronics,food;
    private Contract contract;

    @Before public void setup() {
        Configuration cfg = new Configuration();
        cfg.setProperty("hibernate.connection.driver_class","org.h2.Driver");
        cfg.setProperty("hibernate.connection.url","jdbc:h2:mem:warehouse_"+java.util.UUID.randomUUID());
        cfg.setProperty("hibernate.connection.username","sa");
        cfg.setProperty("hibernate.hbm2ddl.auto","create-drop");
        for (Class<?> c : List.of(Company.class,Contract.class,StorageRoom.class,Rack.class,CargoType.class,Cargo.class)) cfg.addAnnotatedClass(c);
        factory=cfg.buildSessionFactory(); session=factory.openSession(); session.beginTransaction();
        Company company = add(new Company("Company","","",""));
        contract = add(new Contract("D1",LocalDate.of(2026,1,1),LocalDate.of(2027,1,1),company));
        a=add(new StorageRoom("A",10)); b=add(new StorageRoom("B",10));
        ra=add(new Rack("R1",10,a)); rb=add(new Rack("R1",10,b));
        electronics=add(new CargoType("Electronics","")); food=add(new CargoType("Food",""));
    }
    private <T> T add(T entity) { DatabaseValidator.validate(session,entity,false); session.persist(entity); session.flush(); return entity; }
    private Cargo cargo(String name,double volume,Rack rack,CargoType type) { return new Cargo(name,1,volume,contract,rack,type); }
    @After public void cleanup() {
        if(session!=null){if(session.getTransaction().isActive())session.getTransaction().rollback();session.close();}
        if(factory!=null)factory.close();
    }
    @Test public void combinedSearchAndLiteralName() {
        Cargo match=add(cargo("Laptop 100%",2,ra,electronics));
        add(cargo("Laptop",2,rb,electronics)); add(cargo("Apple",1,ra,food));
        assertEquals(3,WarehouseService.searchCargos(session,"",null,null).size());
        assertEquals(2,WarehouseService.searchCargos(session,"",electronics.getId(),null).size());
        assertEquals(2,WarehouseService.searchCargos(session,"",null,a.getId()).size());
        assertEquals(List.of(match),WarehouseService.searchCargos(session,"",electronics.getId(),a.getId()));
        assertEquals(List.of(match),WarehouseService.searchCargos(session,"100%",electronics.getId(),a.getId()));
        assertTrue(WarehouseService.searchCargos(session,"apple",electronics.getId(),a.getId()).isEmpty());
    }
    @Test public void uniquenessAndCapacity() {
        Cargo c=add(cargo("Laptop",8,ra,electronics));
        assertThrows(ValidationException.class,()->DatabaseValidator.validate(session,cargo("Other",3,ra,food),false));
        assertThrows(ValidationException.class,()->DatabaseValidator.validate(session,new Rack("r1",1,a),false));
        assertThrows(ValidationException.class,()->DatabaseValidator.validate(session,new Rack("R2",1,a),false));
        assertThrows(ValidationException.class,()->DatabaseValidator.validate(session,new CargoType(" electronics ",""),false));
        DatabaseValidator.validate(session,new Cargo(c.getId(),"Laptop",1,10,contract,ra,electronics),true);
        assertThrows(ValidationException.class,()->DatabaseValidator.validate(session,new Rack(ra.getId(),"R1",7,a),true));
        assertThrows(ValidationException.class,()->DatabaseValidator.validate(session,new StorageRoom(a.getId(),"A",9),true));
    }
}
