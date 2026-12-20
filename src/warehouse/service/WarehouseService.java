package warehouse.service;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import warehouse.database.BaseDao;
import warehouse.model.Cargo;
import warehouse.model.CargoType;
import warehouse.model.Company;
import warehouse.model.Contract;
import warehouse.model.Rack;
import warehouse.model.StorageRoom;

import java.util.List;

public class WarehouseService {
    /** WARN фиксирует запрет удаления связанных сущностей; DEBUG — расчёт показателей. */
    private static final Logger log = LogManager.getLogger(WarehouseService.class);


    private final BaseDao<Company> companyDao =
            new BaseDao<>(Company.class);

    private final BaseDao<Contract> contractDao =
            new BaseDao<>(Contract.class);

    private final BaseDao<StorageRoom> roomDao =
            new BaseDao<>(StorageRoom.class);

    private final BaseDao<Rack> rackDao =
            new BaseDao<>(Rack.class);

    private final BaseDao<CargoType> cargoTypeDao =
            new BaseDao<>(CargoType.class);

    private final BaseDao<Cargo> cargoDao =
            new BaseDao<>(Cargo.class);

    public void addCompany(Company company) {
        companyDao.save(company);
    }

    public void updateCompany(Company company) {
        companyDao.update(company);
    }

    public void removeCompany(Company company) {
        for (Contract linked : getContracts()) {
            if (linked.getCompany() != null && linked.getCompany().getId() == company.getId()) {
                log.warn("Сначала удалите или переназначьте договоры этой компании.");
                throw new IllegalArgumentException("Сначала удалите или переназначьте договоры этой компании.");
            }
        }
        companyDao.deleteById(company.getId());
    }

    public List<Company> getCompanies() {
        return companyDao.findAll();
    }

    public void addContract(Contract contract) {
        contractDao.save(contract);
    }

    public void updateContract(Contract contract) {
        contractDao.update(contract);
    }

    public void removeContract(Contract contract) {
        for (Cargo linked : getCargos()) {
            if (linked.getContract() != null && linked.getContract().getId() == contract.getId()) {
                log.warn("Сначала удалите или переназначьте грузы по этому договору.");
                throw new IllegalArgumentException("Сначала удалите или переназначьте грузы по этому договору.");
            }
        }
        contractDao.deleteById(contract.getId());
    }

    public List<Contract> getContracts() {
        return contractDao.findAll();
    }

    public void addRoom(StorageRoom room) {
        roomDao.save(room);
    }

    public void updateRoom(StorageRoom room) {
        roomDao.update(room);
    }

    public void removeRoom(StorageRoom room) {
        for (Rack linked : getRacks()) {
            if (linked.getRoom() != null && linked.getRoom().getId() == room.getId()) {
                log.warn("Сначала удалите или перенесите стеллажи из этого помещения.");
                throw new IllegalArgumentException("Сначала удалите или перенесите стеллажи из этого помещения.");
            }
        }
        roomDao.deleteById(room.getId());
    }

    public List<StorageRoom> getRooms() {
        return roomDao.findAll();
    }

    public void addRack(Rack rack) {
        rackDao.save(rack);
    }

    public void updateRack(Rack rack) {
        rackDao.update(rack);
    }

    public void removeRack(Rack rack) {
        for (Cargo linked : getCargos()) {
            if (linked.getRack() != null && linked.getRack().getId() == rack.getId()) {
                log.warn("Сначала перенесите или удалите грузы с этого стеллажа.");
                throw new IllegalArgumentException("Сначала перенесите или удалите грузы с этого стеллажа.");
            }
        }
        rackDao.deleteById(rack.getId());
    }

    public List<Rack> getRacks() {
        return rackDao.findAll();
    }

    public void addCargoType(CargoType type) {
        cargoTypeDao.save(type);
    }

    public void updateCargoType(CargoType type) {
        cargoTypeDao.update(type);
    }

    public void removeCargoType(CargoType type) {
        for (Cargo linked : getCargos()) {
            if (linked.getType() != null && linked.getType().getId() == type.getId()) {
                log.warn("Сначала измените тип у связанных грузов или удалите их.");
                throw new IllegalArgumentException("Сначала измените тип у связанных грузов или удалите их.");
            }
        }
        cargoTypeDao.deleteById(type.getId());
    }

    public List<CargoType> getCargoTypes() {
        return cargoTypeDao.findAll();
    }

    public void addCargo(Cargo cargo) {
        cargoDao.save(cargo);
    }

    public void updateCargo(Cargo cargo) {
        cargoDao.update(cargo);
    }

    public void removeCargo(Cargo cargo) {
        cargoDao.deleteById(cargo.getId());
    }

    public List<Cargo> getCargos() {
        return cargoDao.findAll();
    }

    /** Поиск в MySQL: все заданные условия соединяются через AND. */
    public List<Cargo> searchCargos(String name, Integer typeId, Integer roomId) {
        try (org.hibernate.Session session = warehouse.database.HibernateUtil.getSessionFactory().openSession()) {
            return searchCargos(session, name, typeId, roomId);
        }
    }

    /** Отдельный метод позволяет проверять запрос в тестовой базе. */
    public static List<Cargo> searchCargos(org.hibernate.Session session, String name, Integer typeId, Integer roomId) {
        String text = name == null ? "" : name.strip().toLowerCase(java.util.Locale.ROOT);
        String hql = "select c from Cargo c left join c.type t left join c.rack r left join r.room w where 1=1";
        if (!text.isEmpty()) hql += " and locate(:name, lower(c.name)) > 0";
        if (typeId != null) hql += " and t.id = :typeId";
        if (roomId != null) hql += " and w.id = :roomId";
        var query = session.createQuery(hql + " order by c.id", Cargo.class);
        if (!text.isEmpty()) query.setParameter("name", text);
        if (typeId != null) query.setParameter("typeId", typeId);
        if (roomId != null) query.setParameter("roomId", roomId);
        return query.getResultList();
    }

    public double getWarehouseFillPercentage() {
        double totalCapacity = 0;
        double usedVolume = 0;

        for (Rack rack : rackDao.findAll()) {
            if (rack.getRoom() != null) {
                totalCapacity += rack.getCapacity();
            }
        }

        for (Cargo cargo : cargoDao.findAll()) {
            Rack rack = cargo.getRack();

            if (rack != null && rack.getRoom() != null) {
                usedVolume += cargo.getVolume();
            }
        }

        log.debug("Заполненность склада: вместимость={}, занятый объём={}", totalCapacity, usedVolume);
        if (totalCapacity == 0) {
            return 0;
        }

        return usedVolume / totalCapacity * 100;
    }

    public int getCargoQuantityByType(String typeName) {
        int totalQuantity = 0;

        for (Cargo cargo : cargoDao.findAll()) {
            CargoType type = cargo.getType();

            if (type != null && type.getName() != null
                    && type.getName().equals(typeName)) {

                totalQuantity += cargo.getQuantity();
            }
        }

        log.debug("Расчёт количества грузов по типу завершён: {}", totalQuantity);
        return totalQuantity;
    }
}