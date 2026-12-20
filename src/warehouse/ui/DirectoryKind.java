package warehouse.ui;

import warehouse.model.*;
import warehouse.service.WarehouseService;
import java.util.List;
import java.time.LocalDate;

/** Описание пяти справочников: колонки, загрузка и операции с сущностями. */
enum DirectoryKind {
    COMPANIES("Компании", "компанию", "Контрагенты и контактные данные", "Название", "Адрес", "Телефон", "Email"),
    CONTRACTS("Договоры", "договор", "Договоры хранения и их сроки", "Номер", "Компания", "Начало", "Окончание", "Статус"),
    ROOMS("Помещения", "помещение", "Складские помещения и вместимость", "Название", "Вместимость"),
    RACKS("Стеллажи", "стеллаж", "Размещение стеллажей по помещениям", "Номер", "Помещение", "Вместимость"),
    TYPES("Типы грузов", "тип груза", "Категории и описание грузов", "Название", "Описание");

    final String title, noun, subtitle;
    final String[] columns;
    DirectoryKind(String title, String noun, String subtitle, String... columns) {
        this.title = title; this.noun = noun; this.subtitle = subtitle;
        this.columns = new String[columns.length + 1];
        this.columns[0] = "ID";
        System.arraycopy(columns, 0, this.columns, 1, columns.length);
    }
    static DirectoryKind of(String title) {
        for (DirectoryKind k : values()) if (k.title.equals(title)) return k;
        throw new IllegalArgumentException(title);
    }
    List<?> load(WarehouseService s) {
        return switch (this) {
            case COMPANIES -> s.getCompanies(); case CONTRACTS -> s.getContracts();
            case ROOMS -> s.getRooms(); case RACKS -> s.getRacks(); case TYPES -> s.getCargoTypes();
        };
    }
    Object[] row(Object entity) {
        return switch (this) {
            case COMPANIES -> { Company c = (Company) entity; yield new Object[]{c.getId(), c.getName(), c.getAddress(), c.getPhone(), c.getEmail()}; }
            case CONTRACTS -> { Contract c = (Contract) entity; yield new Object[]{c.getId(), c.getNumber(), c.getCompany()==null?"—":java.util.Objects.toString(c.getCompany().getName(),"—"), c.getStartDate(), c.getEndDate(), status(c)}; }
            case ROOMS -> { StorageRoom r = (StorageRoom) entity; yield new Object[]{r.getId(), r.getName(), r.getCapacity()}; }
            case RACKS -> { Rack r = (Rack) entity; yield new Object[]{r.getId(), r.getNumber(), r.getRoom()==null?"—":java.util.Objects.toString(r.getRoom().getName(),"—"), r.getCapacity()}; }
            case TYPES -> { CargoType t = (CargoType) entity; yield new Object[]{t.getId(), t.getName(), t.getDescription()}; }
        };
    }
    private static String status(Contract c) {
        if (c.getStartDate()==null || c.getEndDate()==null) return "Без срока";
        LocalDate now = LocalDate.now();
        if (c.getEndDate().isBefore(now)) return "Завершён";
        if (c.getStartDate().isAfter(now)) return "Ожидает";
        return "Действует";
    }
    void remove(WarehouseService s, Object entity) {
        switch (this) {
            case COMPANIES -> s.removeCompany((Company) entity);
            case CONTRACTS -> s.removeContract((Contract) entity);
            case ROOMS -> s.removeRoom((StorageRoom) entity);
            case RACKS -> s.removeRack((Rack) entity);
            case TYPES -> s.removeCargoType((CargoType) entity);
        }
    }
}
