package warehouse.validation;

import org.hibernate.Session;
import warehouse.model.*;
import java.util.List;
import static warehouse.validation.WarehouseValidator.*;

/** Проверки существующих записей в той же транзакции, что и запись DAO. */
public final class DatabaseValidator {
    private DatabaseValidator() {}

    public static void validate(Session s, Object entity, boolean update) {
        WarehouseValidator.validate(entity);
        int id = id(entity);
        require(update ? id > 0 : id == 0, update ? "Некорректный ID для изменения." : "Новая запись не должна иметь ID.");
        if (update) require(s.find(entity.getClass(), id) != null, "Запись больше не существует. Обновите список.");
        if (entity instanceof Company c) {
            require(all(s, Company.class).stream().noneMatch(x -> x.getId()!=id && sameName(x.getName(), c.getName())), "Компания с таким названием уже существует.");
        } else if (entity instanceof Contract c) {
            int companyId = c.getCompany().getId();
            require(s.find(Company.class, companyId) != null, "Компания не найдена.");
            require(all(s, Contract.class).stream().noneMatch(x -> x.getId()!=id && sameName(x.getNumber(), c.getNumber())), "Договор с таким номером уже существует.");
        } else if (entity instanceof CargoType t) {
            require(all(s, CargoType.class).stream().noneMatch(x -> x.getId()!=id && sameName(x.getName(), t.getName())), "Тип груза с таким названием уже существует.");
        } else if (entity instanceof StorageRoom r) {
            require(all(s, StorageRoom.class).stream().noneMatch(x -> x.getId()!=id && sameName(x.getName(), r.getName())), "Склад с таким названием уже существует.");
            fits(r.getCapacity(), 0, all(s, Rack.class).stream().filter(x -> x.getRoom()!=null && x.getRoom().getId()==id).map(Rack::getCapacity).toList(), "Вместимость склада меньше суммарной вместимости его стеллажей.");
        } else if (entity instanceof Rack r) {
            int roomId = r.getRoom().getId();
            StorageRoom room = s.find(StorageRoom.class, roomId);
            require(room != null, "Склад не найден.");
            List<Rack> neighbors = all(s, Rack.class).stream().filter(x -> x.getId()!=id && x.getRoom()!=null && x.getRoom().getId()==roomId).toList();
            require(neighbors.stream().noneMatch(x -> sameName(x.getNumber(), r.getNumber())), "Стеллаж с таким номером уже есть на этом складе.");
            fits(room.getCapacity(), r.getCapacity(), neighbors.stream().map(Rack::getCapacity).toList(), "Суммарная вместимость стеллажей превышает вместимость склада.");
            fits(r.getCapacity(), 0, all(s, Cargo.class).stream().filter(x -> x.getRack()!=null && x.getRack().getId()==id).map(Cargo::getVolume).toList(), "Нельзя уменьшить вместимость стеллажа ниже объёма размещённых грузов.");
        } else if (entity instanceof Cargo c) {
            require(s.find(CargoType.class, c.getType().getId()) != null, "Тип груза не найден.");
            require(s.find(Contract.class, c.getContract().getId()) != null, "Договор не найден.");
            Rack rack = s.find(Rack.class, c.getRack().getId());
            require(rack != null && rack.getRoom() != null, "Стеллаж или его склад не найден.");
            List<Cargo> cargos = all(s, Cargo.class);
            fits(rack.getCapacity(), c.getVolume(), cargos.stream().filter(x -> x.getId()!=id && x.getRack()!=null && x.getRack().getId()==rack.getId()).map(Cargo::getVolume).toList(), "На выбранном стеллаже недостаточно свободного объёма.");
            int roomId = rack.getRoom().getId();
            fits(rack.getRoom().getCapacity(), c.getVolume(), cargos.stream().filter(x -> x.getId()!=id && x.getRack()!=null && x.getRack().getRoom()!=null && x.getRack().getRoom().getId()==roomId).map(Cargo::getVolume).toList(), "На выбранном складе недостаточно свободного объёма.");
        }
    }

    private static <T> List<T> all(Session s, Class<T> type) {
        return s.createQuery("from " + type.getSimpleName(), type).getResultList();
    }

    private static int id(Object x) {
        if (x instanceof Cargo c) return c.getId();
        if (x instanceof Company c) return c.getId();
        if (x instanceof Contract c) return c.getId();
        if (x instanceof StorageRoom r) return r.getId();
        if (x instanceof Rack r) return r.getId();
        if (x instanceof CargoType t) return t.getId();
        throw new ValidationException("Неизвестный тип записи.");
    }
}
