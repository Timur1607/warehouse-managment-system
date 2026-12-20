package warehouse.ui;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import warehouse.database.BaseDao;
import warehouse.model.Cargo;
import warehouse.service.CargoFileException;
import warehouse.service.CargoFileService;
import warehouse.model.CargoType;
import warehouse.model.StorageRoom;
import warehouse.service.WarehouseService;
import warehouse.validation.FileRowValidator;
import warehouse.service.CargoXmlService;
import warehouse.service.WarehouseReportService;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.filechooser.FileSystemView;
import javax.swing.table.DefaultTableModel;
import javax.swing.border.EmptyBorder;
import java.util.LinkedHashMap;
import java.util.Map;
import static warehouse.ui.WarehouseTheme.*;

/**
 * Класс главного графического интерфейса системы управления складом.
 * Отображает список грузов и иэлементы управления данными склада.
 *
 * @author Abkeyev Timur
 */
public class WarehouseFrame {
    /** Протоколирует действия пользователя и исключения файловых операций с причинами. */
    private static final Logger log = LogManager.getLogger(WarehouseFrame.class);


    private JFrame frame;
    private final BaseDao<Cargo> cargoDao = new BaseDao<>(Cargo.class);

    private JButton addButton;
    private JButton editButton;
    private JButton deleteButton;
    private JButton refreshButton;
    private JTable cargoTable;
    private DefaultTableModel tableModel;
    private JScrollPane scrollPane;
    private JTextField searchField;
    private record FilterChoice(Integer id, String label) {
        @Override public String toString() { return label; }
    }
    private JComboBox<FilterChoice> typeComboBox, roomComboBox;
    private JButton resetFiltersButton;
    private final WarehouseService warehouseService = new WarehouseService();
    private JButton searchButton;
    private JPanel content;
    private JPanel cargoPage;
    private JLabel breadcrumb;
    private JLabel sourceLabel;
    private JLabel countLabel;
    private JButton themeButton;
    private JPopupMenu importMenu;
    private JPopupMenu exportMenu;
    private JMenuItem prepareReportItem;
    private boolean reportRunning;
    private final Map<String,JButton> navigation = new LinkedHashMap<>();
    private String currentPage = "Обзор";
    private final CargoXmlService xmlService = new CargoXmlService();
    private final CargoFileService fileService = new CargoFileService();
    private final WarehouseReportService reportService = new WarehouseReportService();
    private boolean csvMode = false;
    private boolean loadingCargoTypes = false;

    /**
     * Создает и отображает главное окно управления складом.
     * Формирует панель управления, таблицу грузов, поле поиска и элементы фильтрации.
     */
    public void show() {
        frame = new JFrame("Управление складом");
        frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        frame.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                log.info("Пользователь закрыл главное окно");
            }
        });
        frame.setMinimumSize(new Dimension(1080, 700));
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        frame.setSize(Math.max(1080, Math.min(1440, screen.width - 80)),
                Math.max(700, Math.min(900, screen.height - 100)));
        frame.setLocationRelativeTo(null);

        JPanel root = panel(new BorderLayout(), "background");
        root.add(createSidebar(), BorderLayout.WEST);
        JPanel main = panel(new BorderLayout(), "background");
        main.add(createHeader(), BorderLayout.NORTH);
        content = panel(new BorderLayout(), "background");
        content.setBorder(new EmptyBorder(24, 26, 24, 26));
        main.add(content, BorderLayout.CENTER);
        root.add(main, BorderLayout.CENTER);
        frame.setContentPane(root);
        cargoPage = createCargoPage();
        loadCargoTypes();
        typeComboBox.addActionListener(e -> searchCargo());
        roomComboBox.addActionListener(e -> searchCargo());
        loadCargoData();
        showPage("Обзор");
        frame.setVisible(true);
        log.info("Главное окно открыто");
    }

    private JPanel createSidebar() {
        JPanel sidebar = panel(new BorderLayout(0, 20), "sidebar");
        sidebar.setPreferredSize(new Dimension(222, 1));
        sidebar.setBorder(new EmptyBorder(26, 14, 18, 14));
        JPanel links = panel(new GridBagLayout(), "sidebar");
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx=0; gbc.gridy=0; gbc.weightx=1; gbc.fill=GridBagConstraints.HORIZONTAL;
        gbc.insets=new Insets(6, 8, 7, 0);
        links.add(label("РАБОЧЕЕ ПРОСТРАНСТВО", 10, true, "sidebarText"), gbc);
        for (String name : new String[]{"Обзор", "Грузы", "Компании", "Договоры", "Помещения", "Стеллажи", "Типы грузов"}) {
            if (name.equals("Компании")) {
                gbc.gridy++; gbc.insets=new Insets(22,8,7,0);
                links.add(label("СПРАВОЧНИКИ",10,true,"sidebarText"),gbc);
            }
            JButton nav = button(name, "normal");
            nav.setIcon(new NavIcon(name)); nav.setIconTextGap(11);
            nav.setHorizontalAlignment(SwingConstants.LEFT);
            nav.setBorder(new EmptyBorder(12, 12, 12, 12));
            nav.setPreferredSize(new Dimension(190,44));
            nav.setFocusPainted(false);
            role(nav,"sidebar","sidebarText");
            nav.addActionListener(e -> showPage(name));
            navigation.put(name,nav);
            gbc.gridy++; gbc.insets=new Insets(2,0,2,0); links.add(nav,gbc);
        }
        gbc.gridy++;gbc.weighty=1;gbc.fill=GridBagConstraints.BOTH;links.add(panel(new BorderLayout(),"sidebar"),gbc);
        sidebar.add(links, BorderLayout.CENTER);
        JPanel footer = panel(new GridLayout(0,1,0,10), "sidebar");
        themeButton=button("Тёмная тема", "normal"); themeButton.setHorizontalAlignment(SwingConstants.LEFT);
        role(themeButton,"sidebar","sidebarText"); themeButton.addActionListener(e -> toggleTheme());
        footer.add(themeButton);
        sidebar.add(footer, BorderLayout.SOUTH);
        return sidebar;
    }

    private JPanel createHeader() {
        JPanel header = panel(new BorderLayout(), "surface");
        header.setBorder(new EmptyBorder(16,26,16,26));
        breadcrumb=label("Склад  /  Обзор",14,true,"text");
        header.add(breadcrumb,BorderLayout.WEST);
        sourceLabel=label("Источник: MySQL",12,false,"muted");
        header.add(sourceLabel,BorderLayout.EAST);
        return header;
    }

    private void toggleTheme() {
        install(!isDark());
        log.info("Изменена тема: {}", isDark() ? "тёмная" : "светлая");
        SwingUtilities.updateComponentTreeUI(frame);
        // Страница грузов может быть временно снята с окна.
        if (!"Грузы".equals(currentPage)) SwingUtilities.updateComponentTreeUI(cargoPage);
        SwingUtilities.updateComponentTreeUI(importMenu);
        SwingUtilities.updateComponentTreeUI(exportMenu);
        WarehouseTheme.refresh(frame); WarehouseTheme.refresh(cargoPage);
        themeButton.setText(isDark()?"Светлая тема":"Тёмная тема");
        updateNavigation();
    }

    private void updateNavigation() {
        for (Map.Entry<String,JButton> item:navigation.entrySet()) {
            boolean active=item.getKey().equals(currentPage);
            role(item.getValue(),active?"primary":"sidebar",active?"white":"sidebarText");
        }
    }

    private void showPage(String name) {
        if (cargoTable.isEditing() && !cargoTable.getCellEditor().stopCellEditing()) return;
        currentPage=name;
        log.info("Открыт раздел: {}", name);
        breadcrumb.setText("Склад  /  "+name);
        sourceLabel.setText(name.equals("Грузы") && csvMode?"Источник: локальный файл":"Источник: MySQL");
        content.removeAll();
        JPanel page;
        if (name.equals("Грузы")) {
            if (!csvMode) {
                loadCargoTypes();
                searchCargo();
            }
            page=cargoPage;
        }
        else if (name.equals("Обзор")) page=new WarehouseOverview().create(() -> showPage("Грузы"), () -> showPage("Обзор"));
        else page=new DirectoryPanel().create(name);
        content.add(page,BorderLayout.CENTER);
        updateNavigation();
        content.revalidate();content.repaint();
    }

    private JPanel createCargoPage() {
        JPanel page=panel(new BorderLayout(0,18),"background");
        JPanel header=panel(new BorderLayout(10,0),"background");
        JPanel titles=panel(new GridLayout(0,1,0,5),"background");
        titles.add(label("УПРАВЛЕНИЕ СКЛАДОМ",11,true,"primary"));
        titles.add(label("Грузы",29,true,"text"));
        titles.add(label("Учёт, размещение и перемещение грузов",13,false,"muted"));
        header.add(titles,BorderLayout.CENTER);
        JPanel topActions=panel(new FlowLayout(FlowLayout.RIGHT,8,12),"background");
        JButton importButton=button("Импорт  ▾","normal");
        importMenu=new JPopupMenu();
        menuItem(importMenu,"Импорт CSV",this::importCsv);
        menuItem(importMenu,"Импорт XML",this::importXml);
        importButton.addActionListener(e -> importMenu.show(importButton,0,importButton.getHeight()));
        JButton exportButton=button("Экспорт  ▾","normal");
        exportMenu=new JPopupMenu();
        menuItem(exportMenu,"Экспорт CSV",this::exportCsv);
        menuItem(exportMenu,"Экспорт XML",this::exportXml);
        exportMenu.addSeparator();
        menuItem(exportMenu,"Отчёт PDF",() -> exportReport(true));
        menuItem(exportMenu,"Отчёт HTML",() -> exportReport(false));
        exportButton.addActionListener(e -> exportMenu.show(exportButton,0,exportButton.getHeight()));
        addButton=button("+ Добавить груз","primary");addButton.addActionListener(e -> showAddCargoDialog());
        topActions.add(importButton);topActions.add(exportButton);topActions.add(addButton);header.add(topActions,BorderLayout.EAST);
        page.add(header,BorderLayout.NORTH);

        JPanel tableCard=card(new BorderLayout(0,14));
        JPanel toolbar=panel(new BorderLayout(0,10),"surface");
        JPanel row1=panel(new BorderLayout(8,0),"surface");
        row1.add(label("Список грузов",17,true,"text"),BorderLayout.WEST);
        JPanel rowActions=panel(new FlowLayout(FlowLayout.RIGHT,6,0),"surface");
        editButton=button("Изменить","normal");editButton.addActionListener(e -> showEditCargoDialog());
        deleteButton=button("Удалить","danger");deleteButton.addActionListener(e -> deleteSelectedCargo());
        refreshButton=button("Обновить","normal");refreshButton.addActionListener(e -> refreshFromDatabase());
        rowActions.add(editButton);rowActions.add(deleteButton);rowActions.add(refreshButton);row1.add(rowActions,BorderLayout.EAST);
        toolbar.add(row1,BorderLayout.NORTH);
        JPanel filters=panel(new FlowLayout(FlowLayout.LEFT,8,0),"surface");
        searchField=new JTextField(21);searchField.putClientProperty("JTextField.placeholderText","Поиск по названию груза");searchField.addActionListener(e -> searchCargo());
        searchField.setPreferredSize(new Dimension(185,38));
        typeComboBox=new JComboBox<>();typeComboBox.setPreferredSize(new Dimension(145,38));
        roomComboBox=new JComboBox<>();roomComboBox.setPreferredSize(new Dimension(145,38));
        resetFiltersButton=button("Сбросить","normal");resetFiltersButton.addActionListener(e -> resetFilters());
        searchButton=button("Найти","normal");searchButton.addActionListener(e -> searchCargo());
        filters.add(searchField);filters.add(typeComboBox);filters.add(roomComboBox);filters.add(searchButton);filters.add(resetFiltersButton);
        toolbar.add(filters,BorderLayout.CENTER);tableCard.add(toolbar,BorderLayout.NORTH);
        String[] columns={"ID","Название","Тип","Количество","Объем","Склад","Стеллаж","Договор"};
        tableModel=new DefaultTableModel(columns,0){
            @Override public boolean isCellEditable(int row,int column){return csvMode && column!=0;}
        };
        cargoTable=new JTable(tableModel);cargoTable.setRowHeight(42);cargoTable.setFillsViewportHeight(true);
        cargoTable.setDefaultEditor(Object.class, new DefaultCellEditor(new JTextField()) {
            private Object validated;
            @Override public boolean stopCellEditing() {
                int r = cargoTable.convertRowIndexToModel(cargoTable.getEditingRow());
                int c = cargoTable.convertColumnIndexToModel(cargoTable.getEditingColumn());
                Object[] values = new Object[tableModel.getColumnCount()];
                for (int i = 0; i < values.length; i++) values[i] = tableModel.getValueAt(r, i);
                values[c] = super.getCellEditorValue();
                try {
                    validated = FileRowValidator.row(values, r + 1, new java.util.HashSet<>())[c];
                    return super.stopCellEditing();
                } catch (CargoFileException e) {
                    JOptionPane.showMessageDialog(frame, e.getMessage(), "Ошибка ввода", JOptionPane.ERROR_MESSAGE);
                    return false;
                }
            }
            @Override public Object getCellEditorValue() { return validated; }
        });
        cargoTable.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        cargoTable.getTableHeader().setReorderingAllowed(false);
        cargoTable.getTableHeader().setPreferredSize(new Dimension(1,38));
        cargoTable.getTableHeader().setFont(new Font(Font.SANS_SERIF,Font.BOLD,12));
        int[] widths={45,190,125,95,75,130,90,95};
        for(int i=0;i<widths.length;i++)cargoTable.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        cargoTable.getColumnModel().getColumn(0).setMaxWidth(65);
        cargoTable.getSelectionModel().addListSelectionListener(e -> updateActionState());
        cargoTable.addMouseListener(new java.awt.event.MouseAdapter(){
            @Override public void mouseClicked(java.awt.event.MouseEvent e){if(!csvMode&&e.getClickCount()==2&&cargoTable.rowAtPoint(e.getPoint())>=0)showEditCargoDialog();}
        });
        scrollPane=new JScrollPane(cargoTable);scrollPane.setBorder(null);tableCard.add(scrollPane,BorderLayout.CENTER);
        countLabel=label("Записей: 0",12,false,"muted");
        tableModel.addTableModelListener(e -> updateActionState());
        tableCard.add(countLabel,BorderLayout.SOUTH);
        page.add(tableCard,BorderLayout.CENTER);
        updateActionState();return page;
    }

    private void menuItem(JPopupMenu menu,String name,Runnable action){
        JMenuItem item=new JMenuItem(name);item.addActionListener(e->action.run());menu.add(item);
    }

    private void updateActionState(){
        if(countLabel==null)return;
        boolean selected=cargoTable.getSelectedRow()>=0;
        addButton.setEnabled(!csvMode);editButton.setEnabled(!csvMode&&selected);deleteButton.setEnabled(!csvMode&&selected);
        searchField.setEnabled(!csvMode);typeComboBox.setEnabled(!csvMode);searchButton.setEnabled(!csvMode);roomComboBox.setEnabled(!csvMode);resetFiltersButton.setEnabled(!csvMode);
        countLabel.setText("Записей: "+tableModel.getRowCount()+(csvMode?"  •  Файловый режим (MySQL не изменяется)":"  •  MySQL"));
        if("Грузы".equals(currentPage))sourceLabel.setText(csvMode?"Источник: локальный файл":"Источник: MySQL");
    }

    private void refreshFromDatabase(){
        log.debug("Запрошено обновление данных из MySQL");
        if(cargoTable.isEditing()&&!cargoTable.getCellEditor().stopCellEditing())return;
        if(csvMode && JOptionPane.showConfirmDialog(frame,"Вернуться к MySQL? Несохранённые изменения файла будут потеряны.","Обновление",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION)return;
        csvMode=false;
        loadCargoTypes();
        resetFilters();
        updateActionState();
    }

    /**
     * Загружает список грузов из базы данных
     * и отображает их в таблице.
     */
    private void loadCargoData() { searchCargo(); }

    private void resetFilters() {
        loadingCargoTypes = true;
        try {
            searchField.setText("");
            if (typeComboBox.getItemCount() > 0) typeComboBox.setSelectedIndex(0);
            if (roomComboBox.getItemCount() > 0) roomComboBox.setSelectedIndex(0);
        } finally { loadingCargoTypes = false; }
        searchCargo();
    }

    /**
     * Открывает форму добавления груза
     * и сохраняет новый груз в базе данных.
     */
    private void showAddCargoDialog() {
        if (csvMode) return;
        CargoDialog dialog = new CargoDialog(frame, null);
        Cargo cargo = dialog.showDialog();

        if (cargo == null) {
            return;
        }

        try {
            searchCargo();

            JOptionPane.showMessageDialog(
                    frame,
                    "Груз успешно добавлен!"
            );

        } catch (Exception e) {
            log.error("Ошибка добавления", e);
            JOptionPane.showMessageDialog(
                    frame,
                    "Ошибка добавления: " + e.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Открывает форму редактирования выбранного груза
     * и сохраняет изменения в базе данных.
     */
    private void showEditCargoDialog() {
        if (csvMode) return;
        int selectedRow = cargoTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Сначала выберите груз в таблице."
            );
            return;
        }

        int modelRow = cargoTable.convertRowIndexToModel(selectedRow);
        int id = (Integer) tableModel.getValueAt(modelRow, 0);

        try {
            Cargo cargo = cargoDao.findById(id);

            if (cargo == null) {
                log.warn("Груз ID={} не найден при редактировании", id);
                JOptionPane.showMessageDialog(
                        frame,
                        "Груз не найден."
                );
                loadCargoData();
                return;
            }

            CargoDialog dialog = new CargoDialog(frame, cargo);
            Cargo editedCargo = dialog.showDialog();

            if (editedCargo == null) {
                return;
            }

            searchCargo();

            JOptionPane.showMessageDialog(
                    frame,
                    "Груз успешно изменён!"
            );

        } catch (Exception e) {
            log.error("Ошибка редактирования", e);
            JOptionPane.showMessageDialog(
                    frame,
                    "Ошибка редактирования: " + e.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Удаляет выбранный груз после подтверждения пользователя.
     */
    private void deleteSelectedCargo() {
        if (csvMode) return;
        int selectedRow = cargoTable.getSelectedRow();

        if (selectedRow == -1) {
            JOptionPane.showMessageDialog(
                    frame,
                    "Сначала выберите груз для удаления.",
                    "Предупреждение",
                    JOptionPane.WARNING_MESSAGE
            );
            return;
        }

        int modelRow = cargoTable.convertRowIndexToModel(selectedRow);

        int id = (Integer) tableModel.getValueAt(modelRow, 0);
        String name = (String) tableModel.getValueAt(modelRow, 1);

        int result = JOptionPane.showConfirmDialog(
                frame,
                "Вы действительно хотите удалить груз \"" + name
                        + "\" (ID " + id + ")?",
                "Подтверждение удаления",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
        );

        if (result != JOptionPane.YES_OPTION) {
            return;
        }

        try {
            cargoDao.deleteById(id);
            searchCargo();

            JOptionPane.showMessageDialog(
                    frame,
                    "Груз успешно удалён!"
            );

        } catch (Exception e) {
            log.error("Ошибка удаления", e);
            JOptionPane.showMessageDialog(
                    frame,
                    "Ошибка удаления: " + e.getMessage(),
                    "Ошибка",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Выполняет поиск по названию, типу и складу одновременно.
     */
    private void searchCargo() {
        if (csvMode || loadingCargoTypes) return;
        log.debug("Поиск грузов по названию, типу и складу");
        try {
            java.util.List<Cargo> results = warehouseService.searchCargos(searchField.getText(),
                    selectedId(typeComboBox), selectedId(roomComboBox));
            tableModel.setRowCount(0);
            for (Cargo cargo : results) {
                tableModel.addRow(new Object[]{cargo.getId(), cargo.getName(),
                        cargo.getType() == null ? "" : cargo.getType().getName(),
                        cargo.getQuantity(), cargo.getVolume(),
                        cargo.getRack() == null || cargo.getRack().getRoom() == null ? "" : cargo.getRack().getRoom().getName(),
                        cargo.getRack() == null ? "" : cargo.getRack().getNumber(),
                        cargo.getContract() == null ? "" : cargo.getContract().getNumber()});
            }
        } catch (Exception e) {
            log.error("Ошибка поиска", e);
            JOptionPane.showMessageDialog(frame, "Ошибка поиска: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

    private Integer selectedId(JComboBox<FilterChoice> box) {
        FilterChoice choice = (FilterChoice) box.getSelectedItem();
        return choice == null ? null : choice.id();
    }

    private void restoreSelection(JComboBox<FilterChoice> box, Integer previous) {
        for (int i = 0; i < box.getItemCount(); i++) {
            if (java.util.Objects.equals(previous, box.getItemAt(i).id())) { box.setSelectedIndex(i); return; }
        }
        box.setSelectedIndex(0);
    }

    private void loadCargoTypes() {
        Integer previousType = selectedId(typeComboBox), previousRoom = selectedId(roomComboBox);
        loadingCargoTypes = true;
        try {
            java.util.List<CargoType> types = warehouseService.getCargoTypes();
            java.util.List<StorageRoom> rooms = warehouseService.getRooms();
            typeComboBox.removeAllItems(); roomComboBox.removeAllItems();
            typeComboBox.addItem(new FilterChoice(null, "Все типы"));
            roomComboBox.addItem(new FilterChoice(null, "Все склады"));
            for (CargoType type : types) typeComboBox.addItem(new FilterChoice(type.getId(), type.getName()));
            for (StorageRoom room : rooms) roomComboBox.addItem(new FilterChoice(room.getId(), room.getName()));
            restoreSelection(typeComboBox, previousType); restoreSelection(roomComboBox, previousRoom);
        } catch (Exception e) {
            log.error("Ошибка загрузки фильтров", e);
            JOptionPane.showMessageDialog(frame, "Ошибка загрузки фильтров: " + e.getMessage(), "Ошибка", JOptionPane.ERROR_MESSAGE);
        } finally { loadingCargoTypes = false; }
    }

    /**
     * Сохраняет текущую таблицу грузов в CSV-файл.
     */
    private void exportCsv() {
        if (cargoTable.isEditing() && !cargoTable.getCellEditor().stopCellEditing()) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Сохранить грузы в CSV");
        chooser.setSelectedFile(new java.io.File("cargo.csv"));

        if (chooser.showSaveDialog(frame)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        java.io.File file = chooser.getSelectedFile();

        if (!file.getName().toLowerCase(java.util.Locale.ROOT)
                .endsWith(".csv")) {
            file = new java.io.File(file.getAbsolutePath() + ".csv");
        }

        if (file.exists()) {
            int answer = JOptionPane.showConfirmDialog(
                    frame,
                    "Файл уже существует. Перезаписать?",
                    "Подтверждение",
                    JOptionPane.YES_NO_OPTION
            );

            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            fileService.save(tableModel, file);
            JOptionPane.showMessageDialog(
                    frame, "CSV-файл успешно сохранён!"
            );
        } catch (CargoFileException ex) {
            log.error("Ошибка экспорта CSV", ex);
            JOptionPane.showMessageDialog(
                    frame, "Ошибка сохранения: " + ex.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Загружает грузы из CSV-файла в таблицу.
     * База данных MySQL при этом не изменяется.
     */
    private void importCsv() {
        if (cargoTable.isEditing() && !cargoTable.getCellEditor().stopCellEditing()) return;
        if (csvMode && JOptionPane.showConfirmDialog(frame,"Заменить текущие данные файла? Несохранённые изменения будут потеряны.","Импорт",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Открыть CSV-файл");

        if (chooser.showOpenDialog(frame)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            fileService.load(tableModel, chooser.getSelectedFile());
            csvMode = true;
            updateActionState();


            JOptionPane.showMessageDialog(
                    frame,
                    "CSV-файл успешно загружен!\n"
                            + "Данные отображаются без изменения MySQL.\n"
                            + "Для возврата к базе нажмите «Обновить»."
            );
        } catch (CargoFileException ex) {
            log.error("Ошибка импорта CSV", ex);
            JOptionPane.showMessageDialog(
                    frame, "Ошибка загрузки: " + ex.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE
            );
        }
    }
    /** Запускает подготовку трёх файлов на рабочем столе одним действием. */


    /** На Windows Swing возвращает системную папку Desktop, включая перенаправление. */
    private static Path desktopDirectory() throws IOException {
        Path home = Path.of(System.getProperty("user.home"));
        if (System.getProperty("os.name", "").toLowerCase(java.util.Locale.ROOT).startsWith("windows")) {
            Path desktop = FileSystemView.getFileSystemView().getHomeDirectory().toPath();
            if (Files.isDirectory(desktop) && !desktop.toAbsolutePath().normalize().equals(home.toAbsolutePath().normalize())) {
                return desktop;
            }
        }
        // XDG/стандартные имена на Linux и macOS, а также запасной путь Windows.
        Path config = Path.of(System.getenv().getOrDefault("XDG_CONFIG_HOME", home.resolve(".config").toString()), "user-dirs.dirs");
        if (Files.isRegularFile(config)) {
            for (String line : Files.readAllLines(config)) {
                if (line.startsWith("XDG_DESKTOP_DIR=\"") && line.endsWith("\"")) {
                    String value = line.substring("XDG_DESKTOP_DIR=\"".length(), line.length() - 1);
                    Path desktop = Path.of(value.replace("$HOME", home.toString()));
                    if (Files.isDirectory(desktop)) return desktop;
                }
            }
        }
        for (Path desktop : new Path[]{home.resolve("Desktop"), home.resolve("Рабочий стол"), home.resolve("OneDrive").resolve("Desktop")}) {
            if (Files.isDirectory(desktop)) return desktop;
        }
        throw new IOException("Не найдена папка рабочего стола");
    }

    private void exportXml() {
        if (cargoTable.isEditing()) {
            if (!cargoTable.getCellEditor().stopCellEditing()) {
                return;
            }
        }

        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Экспорт грузов в XML");

        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File file = chooser.getSelectedFile();

        if (!file.getName().toLowerCase(java.util.Locale.ROOT)
                .endsWith(".xml")) {
            file = new File(file.getParentFile(), file.getName() + ".xml");
        }

        if (file.exists()) {
            int answer = JOptionPane.showConfirmDialog(
                    frame,
                    "Файл уже существует. Перезаписать?",
                    "Подтверждение",
                    JOptionPane.YES_NO_OPTION
            );

            if (answer != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            xmlService.save(tableModel, file);

            JOptionPane.showMessageDialog(
                    frame,
                    "Данные успешно сохранены в XML."
            );
        } catch (CargoFileException ex) {
            log.error("Ошибка экспорта XML", ex);
            JOptionPane.showMessageDialog(
                    frame,
                    ex.getMessage(),
                    "Ошибка экспорта",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    private void importXml() {
        if (cargoTable.isEditing() && !cargoTable.getCellEditor().stopCellEditing()) return;
        if (csvMode && JOptionPane.showConfirmDialog(frame,"Заменить текущие данные файла? Несохранённые изменения будут потеряны.","Импорт",JOptionPane.YES_NO_OPTION)!=JOptionPane.YES_OPTION) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Импорт грузов из XML");

        if (chooser.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) {
            return;
        }

        try {
            xmlService.load(tableModel, chooser.getSelectedFile());

            csvMode = true;
            updateActionState();


            JOptionPane.showMessageDialog(
                    frame,
                    "Данные успешно загружены из XML."
            );
        } catch (CargoFileException ex) {
            log.error("Ошибка импорта XML", ex);
            JOptionPane.showMessageDialog(
                    frame,
                    ex.getMessage(),
                    "Ошибка импорта",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Открывает диалог выбора файла и формирует отчёт из таблицы
     * с использованием XML и соответствующего шаблона JasperReports.
     *
     * @param pdf true для PDF, false для HTML
     */
    private void exportReport(boolean pdf) {
        if (cargoTable.isEditing() && !cargoTable.getCellEditor().stopCellEditing()) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(pdf ? "Сохранить PDF-отчёт" : "Сохранить HTML-отчёт");
        chooser.setSelectedFile(new File(pdf ? "warehouse-report.pdf" : "warehouse-report.html"));
        if (chooser.showSaveDialog(frame) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        String extension = pdf ? ".pdf" : ".html";
        File target = chooser.getSelectedFile();
        if (!target.getName().toLowerCase(java.util.Locale.ROOT).endsWith(extension)) {
            target = new File(target.getAbsolutePath() + extension);
        }
        if (target.exists()) {
            int confirm = JOptionPane.showConfirmDialog(frame,
                    "Файл уже существует. Перезаписать?", "Подтверждение",
                    JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (confirm != JOptionPane.YES_OPTION) {
                return;
            }
        }
        try {
            if (pdf) {
                reportService.exportPdf(tableModel, target);
            } else {
                reportService.exportHtml(tableModel, target);
            }
            JOptionPane.showMessageDialog(frame,
                    "Отчёт сформирован: " + target.getAbsolutePath(),
                    "Готово", JOptionPane.INFORMATION_MESSAGE);
        } catch (CargoFileException ex) {
            log.error("Ошибка формирования отчёта", ex);
            JOptionPane.showMessageDialog(frame,
                    "Ошибка создания отчёта: " + ex.getMessage(),
                    "Ошибка", JOptionPane.ERROR_MESSAGE);
        }
    }

}