package warehouse.ui;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import warehouse.model.*;
import warehouse.service.WarehouseService;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.function.Function;
import java.util.function.ToIntFunction;
import static warehouse.ui.WarehouseTheme.*;

/** Единая форма создания и редактирования записей справочников. */
final class DirectoryDialog extends JDialog {
    /** WARN фиксирует отклонённый ввод, ERROR — ошибку сохранения. */
    private static final Logger log = LogManager.getLogger(DirectoryDialog.class);

    private final DirectoryKind kind;
    private final WarehouseService service;
    private final Object entity;
    private final JPanel fields = panel(new GridBagLayout(), "surface");
    private final JLabel error = label(" ", 12, false, "danger");
    private int fieldIndex;
    private boolean saved;
    private boolean writeAttempted;
    private JTextField name, address, phone, email, capacity, start, end;
    private JTextArea description;
    private JComboBox<Choice<Company>> company;
    private JComboBox<Choice<StorageRoom>> room;

    DirectoryDialog(Window owner, DirectoryKind kind, WarehouseService service, Object entity) {
        super(owner, (entity == null ? "Добавить " : "Изменить ") + kind.noun, ModalityType.APPLICATION_MODAL);
        this.kind = kind; this.service = service; this.entity = entity;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel root = panel(new BorderLayout(0,18), "surface");
        root.setBorder(new EmptyBorder(24,24,20,24));
        JPanel heading = panel(new BorderLayout(12,0), "surface");
        JLabel icon = label("", 20, true, "primary"); icon.setIcon(new NavIcon(kind.title));
        icon.setHorizontalAlignment(SwingConstants.CENTER); icon.setPreferredSize(new Dimension(48,48));
        icon.setOpaque(true); role(icon,"soft","primary"); heading.add(icon,BorderLayout.WEST);
        JPanel titles = panel(new GridLayout(0,1,0,5), "surface");
        titles.add(label(getTitle(),22,true,"text")); titles.add(label(kind.subtitle,12,false,"muted"));
        heading.add(titles,BorderLayout.CENTER); root.add(heading,BorderLayout.NORTH);
        buildFields();
        GridBagConstraints filler = new GridBagConstraints(); filler.gridx=0; filler.gridy=(fieldIndex+1)/2; filler.weighty=1; fields.add(Box.createVerticalGlue(),filler);
        root.add(fields,BorderLayout.CENTER);
        JPanel footer = panel(new BorderLayout(0,10), "surface");
        footer.add(error,BorderLayout.NORTH);
        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT,8,0), "surface");
        JButton cancel = button("Отмена","normal"); cancel.addActionListener(e -> dispose());
        JButton submit = button(entity==null?"Добавить":"Сохранить","primary"); submit.addActionListener(e -> save());
        actions.add(cancel); actions.add(submit); footer.add(actions,BorderLayout.SOUTH);
        footer.add(label("* Обязательные поля",11,false,"muted"),BorderLayout.CENTER);
        root.add(footer,BorderLayout.SOUTH); setContentPane(root);
        getRootPane().setDefaultButton(submit);
        getRootPane().registerKeyboardAction(e->dispose(),KeyStroke.getKeyStroke("ESCAPE"),JComponent.WHEN_IN_FOCUSED_WINDOW);
        pack(); setMinimumSize(new Dimension(590,getHeight())); setSize(Math.max(620,getWidth()),getHeight()); setLocationRelativeTo(owner);
    }

    boolean showDialog() { setVisible(true); return saved; }
    boolean wasWriteAttempted() { return writeAttempted; }

    private void buildFields() {
        switch (kind) {
            case COMPANIES -> {
                Company c=(Company)entity;
                name=text("Название *",c==null?null:c.getName(),true,"Название компании");
                address=text("Адрес",c==null?null:c.getAddress(),true,"Город, улица, дом");
                phone=text("Телефон",c==null?null:c.getPhone(),false,"+7 ...");
                email=text("Email",c==null?null:c.getEmail(),false,"mail@example.ru");
            }
            case CONTRACTS -> {
                Contract c=(Contract)entity;
                name=text("Номер договора *",c==null?null:c.getNumber(),true,"Д-001");
                company=choices(service.getCompanies(),Company::getName,Company::getId,c==null||c.getCompany()==null?0:c.getCompany().getId());
                addField("Компания *",company,true);
                start=text("Дата начала *",c==null?LocalDate.now():c.getStartDate(),false,"ГГГГ-ММ-ДД");
                end=text("Дата окончания *",c==null?LocalDate.now().plusYears(1):c.getEndDate(),false,"ГГГГ-ММ-ДД");
            }
            case ROOMS -> {
                StorageRoom r=(StorageRoom)entity;
                name=text("Название *",r==null?null:r.getName(),true,"Основной склад");
                capacity=text("Вместимость *",r==null?null:r.getCapacity(),true,"Например, 100");
            }
            case RACKS -> {
                Rack r=(Rack)entity;
                name=text("Номер стеллажа *",r==null?null:r.getNumber(),true,"А-01");
                room=choices(service.getRooms(),StorageRoom::getName,StorageRoom::getId,r==null||r.getRoom()==null?0:r.getRoom().getId());
                addField("Помещение *",room,true);
                capacity=text("Вместимость *",r==null?null:r.getCapacity(),true,"Например, 20");
            }
            case TYPES -> {
                CargoType t=(CargoType)entity;
                name=text("Название *",t==null?null:t.getName(),true,"Электроника");
                description=new JTextArea(t==null?"":t.getDescription(),4,30); description.setLineWrap(true); description.setWrapStyleWord(true);
                addField("Описание",new JScrollPane(description),true);
            }
        }
    }
    private JTextField text(String title,Object value,boolean wide,String hint) {
        JTextField field=new JTextField(value==null?"":value.toString()); field.putClientProperty("JTextField.placeholderText",hint);
        addField(title,field,wide); return field;
    }
    private void addField(String title,JComponent component,boolean wide) {
        if (wide && fieldIndex%2!=0) fieldIndex++;
        JPanel field=panel(new BorderLayout(0,7),"surface"); field.add(label(title,13,true,"text"),BorderLayout.NORTH);
        if (!(component instanceof JScrollPane)) component.setPreferredSize(new Dimension(220,41));
        field.add(component,BorderLayout.CENTER);
        GridBagConstraints c=new GridBagConstraints(); c.gridx=fieldIndex%2;c.gridy=fieldIndex/2;c.gridwidth=wide?2:1;c.weightx=1;c.fill=GridBagConstraints.HORIZONTAL;c.anchor=GridBagConstraints.NORTHWEST;c.insets=new Insets(0,0,15,wide?0:8);
        fields.add(field,c); fieldIndex+=wide?2:1;
    }
    private record Choice<T>(T value,String label) { @Override public String toString(){return label;} }
    private <T> JComboBox<Choice<T>> choices(java.util.List<T> records,Function<T,String> name,ToIntFunction<T> id,int selected) {
        JComboBox<Choice<T>> box=new JComboBox<>(); box.addItem(new Choice<>(null,"Выберите значение"));
        for(T record:records){Choice<T> choice=new Choice<>(record,name.apply(record)+"  (ID: "+id.applyAsInt(record)+")");box.addItem(choice);if(id.applyAsInt(record)==selected)box.setSelectedItem(choice);}
        return box;
    }
    private <T> T selected(JComboBox<Choice<T>> box,String message) {
        Choice<T> choice=box.getItemAt(box.getSelectedIndex());
        if(choice==null||choice.value()==null)throw new IllegalArgumentException(message);
        return choice.value();
    }
    private String required(JTextField field,String message){String value=field.getText().trim();if(value.isEmpty())throw new IllegalArgumentException(message);return value;}
    private String optional(JTextField field){return field.getText().trim();}
    private double positiveCapacity(){
        try{double value=Double.parseDouble(capacity.getText().trim().replace(',','.'));if(Double.isFinite(value)&&value>0)return value;}catch(NumberFormatException ignored){}
        throw new IllegalArgumentException("Вместимость должна быть положительным числом.");
    }
    private LocalDate date(JTextField field){try{return LocalDate.parse(field.getText().trim());}catch(DateTimeParseException e){throw new IllegalArgumentException("Введите дату в формате ГГГГ-ММ-ДД.");}}

    private void save() {
        try {
            String value=required(name,"Заполните название или номер.");
            switch(kind){
                case COMPANIES -> {
                    Company c=(Company)entity; String mail=optional(email);
                    if(!mail.isEmpty()&&!mail.matches("[^\\s@]+@[^\\s@]+\\.[^\\s@]+"))throw new IllegalArgumentException("Проверьте адрес электронной почты.");
                    writeAttempted=true;
                    if(c==null)service.addCompany(new Company(value,optional(address),optional(phone),mail));
                    else service.updateCompany(new Company(c.getId(),value,optional(address),optional(phone),mail));
                }
                case CONTRACTS -> {
                    Company parent=selected(company,"Выберите компанию. Если список пуст, добавьте её в справочнике.");
                    LocalDate from=date(start),to=date(end); if(to.isBefore(from))throw new IllegalArgumentException("Дата окончания не может быть раньше начала.");
                    Contract c=(Contract)entity;
                    writeAttempted=true;
                    if(c==null)service.addContract(new Contract(value,from,to,parent));
                    else service.updateContract(new Contract(c.getId(),value,from,to,parent));
                }
                case ROOMS -> {
                    double cap=positiveCapacity();StorageRoom r=(StorageRoom)entity;
                    writeAttempted=true;
                    if(r==null)service.addRoom(new StorageRoom(value,cap));else service.updateRoom(new StorageRoom(r.getId(),value,cap));
                }
                case RACKS -> {
                    double cap=positiveCapacity(); StorageRoom parent=selected(room,"Выберите помещение. Если список пуст, добавьте его в справочнике."); Rack r=(Rack)entity;
                    writeAttempted=true;
                    if(r==null)service.addRack(new Rack(value,cap,parent));else service.updateRack(new Rack(r.getId(),value,cap,parent));
                }
                case TYPES -> {
                    CargoType t=(CargoType)entity; String details=description.getText().trim();
                    writeAttempted=true;
                    if(t==null)service.addCargoType(new CargoType(value,details));else service.updateCargoType(new CargoType(t.getId(),value,details));
                }
            }
            saved=true;dispose();
        }catch(IllegalArgumentException e){log.warn("Ввод в справочнике не прошёл проверку");error.setText(e.getMessage());}
        catch(RuntimeException e){error.setText("Не удалось сохранить запись. Проверьте данные и подключение к MySQL.");log.error("Ошибка сохранения записи справочника", e);}
    }
}
