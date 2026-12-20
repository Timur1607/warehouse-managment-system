package warehouse.ui;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import warehouse.service.WarehouseService;
import warehouse.model.*;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import static warehouse.ui.WarehouseTheme.*;

/** Таблица справочника с поиском, фильтрацией, сортировкой и CRUD. */
final class DirectoryPanel {
    /** Протоколирует загрузку справочника, запреты удаления и ошибки действий пользователя. */
    private static final Logger log = LogManager.getLogger(DirectoryPanel.class);

    private final WarehouseService service = new WarehouseService();
    private DirectoryKind kind;
    private final List<Object> records = new ArrayList<>();
    private DefaultTableModel model;
    private JTable table;
    private TableRowSorter<DefaultTableModel> sorter;
    private JTextField search;
    private JComboBox<String> filter;
    private JButton add, edit, delete;
    private JLabel count, total, message;
    private boolean loading;

    JPanel create(String section) {
        kind = DirectoryKind.of(section);
        JPanel page = panel(new BorderLayout(0,18),"background");
        JPanel top = panel(new BorderLayout(0,16),"background");
        JPanel header = panel(new BorderLayout(10,0),"background");
        JPanel title = panel(new GridLayout(0,1,0,5),"background");
        title.add(label("СПРАВОЧНИКИ",11,true,"primary"));
        title.add(label(kind.title,29,true,"text"));
        title.add(label(kind.subtitle,13,false,"muted")); header.add(title,BorderLayout.CENTER);
        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT,8,12),"background");
        JButton refresh = button("Обновить","normal"); refresh.addActionListener(e -> reload());
        add = button("+ Добавить " + kind.noun,"primary"); add.addActionListener(e -> openDialog(null));
        actions.add(refresh); actions.add(add); header.add(actions,BorderLayout.EAST); top.add(header,BorderLayout.NORTH);

        JPanel summary=card(new BorderLayout(14,0));
        JLabel glyph=label("",18,true,"primary"); glyph.setIcon(new NavIcon(section)); glyph.setHorizontalAlignment(SwingConstants.CENTER);
        glyph.setOpaque(true); role(glyph,"soft","primary"); glyph.setPreferredSize(new Dimension(46,46)); summary.add(glyph,BorderLayout.WEST);
        JPanel summaryText=panel(new GridLayout(0,1,0,3),"surface"); summaryText.add(label("Всего записей",12,false,"muted"));
        total=label("0",24,true,"text"); summaryText.add(total); summary.add(summaryText,BorderLayout.CENTER);
        summary.add(label("Источник: MySQL",12,false,"muted"),BorderLayout.EAST); top.add(summary,BorderLayout.SOUTH);
        page.add(top,BorderLayout.NORTH);

        model=new DefaultTableModel(kind.columns,0){
            @Override public boolean isCellEditable(int r,int c){return false;}
            @Override public Class<?> getColumnClass(int c){
                if(c==0)return Integer.class;
                if((kind==DirectoryKind.ROOMS&&c==2)||(kind==DirectoryKind.RACKS&&c==3))return Double.class;
                if(kind==DirectoryKind.CONTRACTS&&(c==3||c==4))return java.time.LocalDate.class;
                return String.class;
            }
        };
        table=new JTable(model); table.setRowHeight(44); table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION); table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setPreferredSize(new Dimension(1,38)); table.getTableHeader().setFont(new Font(Font.SANS_SERIF,Font.BOLD,12));
        table.getColumnModel().getColumn(0).setPreferredWidth(50); table.getColumnModel().getColumn(0).setMaxWidth(65);
        table.getColumnModel().getColumn(1).setPreferredWidth(220);
        if(kind==DirectoryKind.TYPES)table.getColumnModel().getColumn(2).setPreferredWidth(360);
        table.setDefaultRenderer(String.class,new DefaultTableCellRenderer(){
            @Override public Component getTableCellRendererComponent(JTable t,Object value,boolean selected,boolean focus,int row,int col){
                super.getTableCellRendererComponent(t,value,selected,focus,row,col);
                setText(value==null||value.toString().isBlank()?"—":value.toString());
                setToolTipText(value==null?null:value.toString()); setBorder(new EmptyBorder(0,8,0,8));
                setFont(t.getFont().deriveFont(col==1?Font.BOLD:Font.PLAIN));
                if(!selected&&kind==DirectoryKind.CONTRACTS&&col==5)setForeground(color("Действует".equals(value)?"primary":"muted"));
                return this;
            }
        });
        sorter=new TableRowSorter<>(model); table.setRowSorter(sorter);
        JPanel listCard=card(new BorderLayout(0,13));
        JPanel toolbar=panel(new BorderLayout(0,12),"surface");
        JPanel titleRow=panel(new BorderLayout(8,0),"surface"); titleRow.add(label("Список записей",17,true,"text"),BorderLayout.WEST);
        JPanel rowActions=panel(new FlowLayout(FlowLayout.RIGHT,6,0),"surface");
        edit=button("Изменить","normal"); edit.addActionListener(e -> editSelected());
        delete=button("Удалить","danger"); delete.addActionListener(e -> deleteSelected());
        rowActions.add(edit); rowActions.add(delete); titleRow.add(rowActions,BorderLayout.EAST); toolbar.add(titleRow,BorderLayout.NORTH);
        JPanel searchRow=panel(new FlowLayout(FlowLayout.LEFT,8,0),"surface");
        search=new JTextField(24); search.putClientProperty("JTextField.placeholderText","Поиск по справочнику"); search.setPreferredSize(new Dimension(260,38)); searchRow.add(search);
        if(kind==DirectoryKind.CONTRACTS||kind==DirectoryKind.RACKS){
            filter=new JComboBox<>();filter.setPreferredSize(new Dimension(195,38));filter.addActionListener(e->applyFilter());searchRow.add(filter);
        }
        JButton clear=button("Сбросить","normal");clear.addActionListener(e->{search.setText("");if(filter!=null&&filter.getItemCount()>0)filter.setSelectedIndex(0);});searchRow.add(clear);
        toolbar.add(searchRow,BorderLayout.CENTER); listCard.add(toolbar,BorderLayout.NORTH);
        JScrollPane scroll=new JScrollPane(table); scroll.setBorder(null); listCard.add(scroll,BorderLayout.CENTER);
        JPanel footer=panel(new BorderLayout(0,7),"surface"); count=label("Записей: 0",12,false,"muted");message=label(" ",12,false,"muted"); footer.add(count,BorderLayout.WEST);footer.add(message,BorderLayout.SOUTH);listCard.add(footer,BorderLayout.SOUTH);
        page.add(listCard,BorderLayout.CENTER);
        search.getDocument().addDocumentListener(new DocumentListener(){public void insertUpdate(DocumentEvent e){applyFilter();}public void removeUpdate(DocumentEvent e){applyFilter();}public void changedUpdate(DocumentEvent e){applyFilter();}});
        table.getSelectionModel().addListSelectionListener(e->updateSelection());
        sorter.addRowSorterListener(e->updateCount());
        table.addMouseListener(new MouseAdapter(){@Override public void mouseClicked(MouseEvent e){if(e.getClickCount()==2&&SwingUtilities.isLeftMouseButton(e)&&table.rowAtPoint(e.getPoint())>=0)editSelected();}});
        reload();return page;
    }
    private String parentName(Object value){
        if(value instanceof Contract c)return c.getCompany()==null?"—":java.util.Objects.toString(c.getCompany().getName(),"—");
        if(value instanceof Rack r)return r.getRoom()==null?"—":java.util.Objects.toString(r.getRoom().getName(),"—");
        return "";
    }
    private void reload(){
        loading=true;
        String previous=filter==null?null:(String)filter.getSelectedItem();
        records.clear(); model.setRowCount(0); boolean ok=false;
        try{
            records.addAll(kind.load(service));
            for(Object record:records)model.addRow(kind.row(record));
            if(filter!=null){
                filter.removeAllItems();filter.addItem(kind==DirectoryKind.CONTRACTS?"Все компании":"Все помещения");
                records.stream().map(this::parentName).distinct().sorted().forEach(filter::addItem);
                for(int i=0;i<filter.getItemCount();i++)if(java.util.Objects.equals(previous,filter.getItemAt(i)))filter.setSelectedIndex(i);
            }
            ok=true;setMessage("",false);
        }catch(RuntimeException e){records.clear();model.setRowCount(0);setMessage("Не удалось загрузить данные. Проверьте подключение к MySQL.",true);log.error("Ошибка загрузки справочника", e);}
        finally{loading=false;add.setEnabled(ok);total.setText(String.valueOf(records.size()));applyFilter();updateSelection();}
    }
    private void applyFilter(){
        if(loading)return;
        String q=search.getText().trim().toLowerCase(Locale.ROOT);
        String parent=filter==null||filter.getSelectedIndex()<=0?null:(String)filter.getSelectedItem();
        sorter.setRowFilter(new RowFilter<DefaultTableModel,Integer>(){
            @Override public boolean include(Entry<? extends DefaultTableModel,? extends Integer> entry){
                if(parent!=null&&!parent.equals(entry.getStringValue(2)))return false;
                for(int i=0;i<entry.getValueCount();i++)if(entry.getStringValue(i).toLowerCase(Locale.ROOT).contains(q))return true;
                return false;
            }
        });updateCount();updateSelection();
    }
    private void updateCount(){if(count!=null)count.setText("Показано: "+table.getRowCount()+" из "+records.size());}
    private Object selected(){int row=table.getSelectedRow();if(row<0)return null;int index=table.convertRowIndexToModel(row);return index>=0&&index<records.size()?records.get(index):null;}
    private void updateSelection(){if(edit!=null){boolean enabled=!loading&&selected()!=null;edit.setEnabled(enabled);delete.setEnabled(enabled);}}
    private void editSelected(){Object entity=selected();if(entity!=null)openDialog(entity);}
    private void openDialog(Object entity){
        try{
            DirectoryDialog dialog=new DirectoryDialog(SwingUtilities.getWindowAncestor(table),kind,service,entity);
            boolean saved=dialog.showDialog();
            if(saved || dialog.wasWriteAttempted()){reload();if(saved && add.isEnabled())setMessage(entity==null?"Запись добавлена.":"Изменения сохранены.",false);}
        }catch(RuntimeException e){setMessage("Не удалось открыть форму. Проверьте подключение к MySQL.",true);log.error("Ошибка открытия формы справочника", e);}
    }
    private void deleteSelected(){
        Object entity=selected();if(entity==null)return;
        String name=String.valueOf(kind.row(entity)[1]);
        if(JOptionPane.showConfirmDialog(table,"Удалить запись «"+name+"»?\nЭто действие нельзя отменить.","Подтверждение удаления",JOptionPane.YES_NO_OPTION,JOptionPane.WARNING_MESSAGE)!=JOptionPane.YES_OPTION)return;
        try{kind.remove(service,entity);reload();if(add.isEnabled())setMessage("Запись удалена.",false);}
        catch(IllegalArgumentException e){log.warn("Удаление записи отклонено", e);JOptionPane.showMessageDialog(table,e.getMessage(),"Удаление невозможно",JOptionPane.WARNING_MESSAGE);}
        catch(RuntimeException e){JOptionPane.showMessageDialog(table,"Не удалось удалить запись. Возможно, она связана с другими данными или недоступна база.","Ошибка",JOptionPane.ERROR_MESSAGE);log.error("Ошибка удаления записи справочника", e);}
    }
    private void setMessage(String text,boolean error){message.setText(text.isEmpty()?" ":text);role(message,null,error?"danger":"muted");}
}
