package warehouse.ui;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import warehouse.database.BaseDao;
import warehouse.model.Cargo;
import warehouse.model.CargoType;
import warehouse.model.Contract;
import warehouse.model.Rack;
import warehouse.service.WarehouseService;

import javax.swing.*;
import java.awt.*;
import java.util.List;

/**
 * Диалог добавления и редактирования груза.
 */
public class CargoDialog {
    /** WARN фиксирует некорректный ввод пользователя, ERROR — ошибку открытия формы. */
    private static final Logger log = LogManager.getLogger(CargoDialog.class);


    private final JFrame parent;
    private final Cargo cargo;

    private JTextField nameField;
    private JTextField quantityField;
    private JTextField volumeField;

    private JComboBox<CargoType> typeBox;
    private JComboBox<Rack> rackBox;
    private JComboBox<Contract> contractBox;

    public CargoDialog(JFrame parent, Cargo cargo) {
        this.parent = parent;
        this.cargo = cargo;
    }

    /**
     * Показывает форму, сохраняет груз и возвращает сохранённую запись.
     * При отмене возвращает null.
     */
    public Cargo showDialog() {
        try {
            List<CargoType> types =
                    new BaseDao<>(CargoType.class).findAll();

            List<Rack> racks =
                    new BaseDao<>(Rack.class).findAll();

            List<Contract> contracts =
                    new BaseDao<>(Contract.class).findAll();

            if (types.isEmpty() || racks.isEmpty()
                    || contracts.isEmpty()) {
                JOptionPane.showMessageDialog(
                        parent,
                        "Сначала добавьте типы, стеллажи и договоры."
                );
                return null;
            }

            nameField = new JTextField(
                    cargo == null ? "" : cargo.getName()
            );

            quantityField = new JTextField(
                    cargo == null ? "" :
                            String.valueOf(cargo.getQuantity())
            );

            volumeField = new JTextField(
                    cargo == null ? "" :
                            String.valueOf(cargo.getVolume())
            );

            typeBox = new JComboBox<>(
                    types.toArray(new CargoType[0])
            );

            rackBox = new JComboBox<>(
                    racks.toArray(new Rack[0])
            );

            contractBox = new JComboBox<>(
                    contracts.toArray(new Contract[0])
            );

            typeBox.setRenderer((list, value, index,
                                 selected, focus) ->
                    new JLabel(value == null ? "" : value.getName()));

            rackBox.setRenderer((list, value, index,
                                 selected, focus) ->
                    new JLabel(value == null ? "" :
                            (value.getRoom() == null
                                    ? "Без склада"
                                    : value.getRoom().getName())
                                    + " — " + value.getNumber()));

            contractBox.setRenderer((list, value, index,
                                     selected, focus) ->
                    new JLabel(value == null ? "" : value.getNumber()));

            typeBox.setSelectedIndex(-1); rackBox.setSelectedIndex(-1); contractBox.setSelectedIndex(-1);
            if (cargo != null) {
                for (CargoType type : types) {
                    if (cargo.getType() != null
                            && type.getId() == cargo.getType().getId()) {
                        typeBox.setSelectedItem(type);
                        break;
                    }
                }

                for (Rack rack : racks) {
                    if (cargo.getRack() != null
                            && rack.getId() == cargo.getRack().getId()) {
                        rackBox.setSelectedItem(rack);
                        break;
                    }
                }

                for (Contract contract : contracts) {
                    if (cargo.getContract() != null
                            && contract.getId() == cargo.getContract().getId()) {
                        contractBox.setSelectedItem(contract);
                        break;
                    }
                }
            }

            JPanel panel = new JPanel(new GridLayout(6, 2, 5, 5));

            panel.add(new JLabel("Название:"));
            panel.add(nameField);

            panel.add(new JLabel("Количество:"));
            panel.add(quantityField);

            panel.add(new JLabel("Объем:"));
            panel.add(volumeField);

            panel.add(new JLabel("Тип:"));
            panel.add(typeBox);

            panel.add(new JLabel("Стеллаж:"));
            panel.add(rackBox);

            panel.add(new JLabel("Договор:"));
            panel.add(contractBox);

            while (true) {
                int result = JOptionPane.showConfirmDialog(
                        parent,
                        panel,
                        cargo == null
                                ? "Добавление груза"
                                : "Редактирование груза",
                        JOptionPane.OK_CANCEL_OPTION,
                        JOptionPane.PLAIN_MESSAGE
                );

                if (result != JOptionPane.OK_OPTION) {
                    return null;
                }

                try {
                    String name = nameField.getText().trim();

                    int quantity = Integer.parseInt(
                            quantityField.getText().trim()
                    );

                    double volume = Double.parseDouble(
                            volumeField.getText().trim().replace(',', '.')
                    );

                    if (name.isEmpty() || quantity <= 0
                            || volume <= 0 || !Double.isFinite(volume)) {
                        throw new IllegalArgumentException(
                                "Название не должно быть пустым, "
                                        + "а количество и объем должны быть положительными."
                        );
                    }

                    Cargo resultCargo = new Cargo();
                    if (cargo != null) resultCargo.setId(cargo.getId());

                    resultCargo.setName(name);
                    resultCargo.setQuantity(quantity);
                    resultCargo.setVolume(volume);
                    resultCargo.setType(
                            (CargoType) typeBox.getSelectedItem()
                    );
                    resultCargo.setRack(
                            (Rack) rackBox.getSelectedItem()
                    );
                    resultCargo.setContract(
                            (Contract) contractBox.getSelectedItem()
                    );

                    WarehouseService service = new WarehouseService();
                    if (cargo == null) service.addCargo(resultCargo);
                    else service.updateCargo(resultCargo);
                    return resultCargo;

                } catch (NumberFormatException e) {
                    log.warn("Некорректный числовой ввод в форме груза");
                    JOptionPane.showMessageDialog(
                            parent,
                            "Количество должно быть целым числом, "
                                    + "а объем — числом.",
                            "Ошибка ввода",
                            JOptionPane.ERROR_MESSAGE
                    );
                } catch (IllegalArgumentException e) {
                    log.warn("Данные груза не прошли проверку");
                    JOptionPane.showMessageDialog(
                            parent,
                            e.getMessage(),
                            "Ошибка ввода",
                            JOptionPane.ERROR_MESSAGE
                    );
                } catch (RuntimeException e) {
                    log.error("Ошибка сохранения груза", e);
                    JOptionPane.showMessageDialog(parent, "Не удалось сохранить груз. Проверьте подключение к MySQL.", "Ошибка", JOptionPane.ERROR_MESSAGE);
                }
            }

        } catch (Exception e) {
            log.error("Ошибка открытия формы груза", e);
            JOptionPane.showMessageDialog(
                    parent,
                    "Ошибка открытия формы: " + e.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE
            );
            return null;
        }
    }
}