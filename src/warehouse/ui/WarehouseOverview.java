package warehouse.ui;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import warehouse.model.*;
import warehouse.service.WarehouseService;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.List;
import java.util.Locale;
import static warehouse.ui.WarehouseTheme.*;

/** Обзор склада на основе актуальных данных MySQL. */
final class WarehouseOverview {
    /** DEBUG фиксирует загрузку обзора, ERROR — её сбой. */
    private static final Logger log = LogManager.getLogger(WarehouseOverview.class);

    private final WarehouseService service = new WarehouseService();
    JPanel create(Runnable openCargo, Runnable reload) {
        JPanel page = panel(new BorderLayout(0, 18), "background");
        JPanel header = panel(new BorderLayout(), "background");
        JPanel titles = panel(new GridLayout(0,1,0,5), "background");
        titles.add(label("РАБОЧЕЕ ПРОСТРАНСТВО", 11, true, "primary"));
        titles.add(label("Обзор склада", 29, true, "text"));
        titles.add(label("Актуальные данные о грузах, помещениях и контрагентах", 13, false, "muted"));
        header.add(titles, BorderLayout.CENTER);
        JPanel actions = panel(new FlowLayout(FlowLayout.RIGHT,8,12), "background");
        JButton refresh = button("Обновить", "normal"); refresh.addActionListener(e -> reload.run());
        JButton go = button("К списку грузов", "primary"); go.addActionListener(e -> openCargo.run());
        actions.add(refresh); actions.add(go); header.add(actions, BorderLayout.EAST);
        page.add(header, BorderLayout.NORTH);
        try {
            log.debug("Загрузка показателей обзора");
            List<Cargo> cargos = service.getCargos();
            List<StorageRoom> rooms = service.getRooms();
            List<Rack> racks = service.getRacks();
            List<Company> companies = service.getCompanies();
            JPanel body = panel(new BorderLayout(0,16), "background");
            JPanel metrics = panel(new GridLayout(1,4,12,0), "background");
            metrics.add(metric("Грузы", cargos.size(), "Позиций в базе"));
            metrics.add(metric("Помещения", rooms.size(), "Складские помещения"));
            metrics.add(metric("Стеллажи", racks.size(), "Места хранения"));
            metrics.add(metric("Компании", companies.size(), "Контрагенты"));
            body.add(metrics, BorderLayout.NORTH);
            JPanel middle = panel(new GridLayout(1,2,14,0), "background");
            JPanel roomCard = card(new BorderLayout(0,12));
            roomCard.add(label("Размещение по помещениям", 17,true,"text"),BorderLayout.NORTH);
            JPanel roomList = panel(new GridLayout(0,1,0,12),"surface");
            if (rooms.isEmpty()) roomList.add(label("Нет помещений",14,false,"muted"));
            for(StorageRoom room:rooms) {
                double used = cargos.stream().filter(c -> c.getRack()!=null && c.getRack().getRoom()!=null && c.getRack().getRoom().getId()==room.getId()).mapToDouble(Cargo::getVolume).sum();
                double cap = racks.stream().filter(r -> r.getRoom()!=null && r.getRoom().getId()==room.getId()).mapToDouble(Rack::getCapacity).sum();
                JPanel row = panel(new BorderLayout(0,5),"surface");
                row.add(label(room.getName(),14,true,"text"),BorderLayout.NORTH);
                JProgressBar bar = new JProgressBar(0,100); bar.setPreferredSize(new Dimension(1,10));
                bar.setValue(cap>0?(int)Math.min(100,Math.max(0,used/cap*100)):0); role(bar,null,"primary");
                row.add(bar,BorderLayout.CENTER);
                row.add(label(cap>0?String.format(Locale.ROOT,"%.1f / %.1f м³  •  %.0f%%",used,cap,used/cap*100):String.format(Locale.ROOT,"%.1f м³ • ёмкость стеллажей не задана",used),12,false,"muted"),BorderLayout.SOUTH);
                roomList.add(row);
            }
            JPanel roomWrap=panel(new BorderLayout(),"surface");roomWrap.add(roomList,BorderLayout.NORTH);
            JScrollPane roomScroll = new JScrollPane(roomWrap); roomScroll.setBorder(null); roomCard.add(roomScroll,BorderLayout.CENTER);
            middle.add(roomCard);
            JPanel typeCard=card(new BorderLayout(0,12));typeCard.add(label("Грузы по типам",17,true,"text"),BorderLayout.NORTH);
            JPanel typeList=panel(new GridLayout(0,1,0,10),"surface");
            List<CargoType> types=service.getCargoTypes();
            if(types.isEmpty())typeList.add(label("Нет типов грузов",14,false,"muted"));
            for(CargoType type:types){
                long n=cargos.stream().filter(c->c.getType()!=null&&c.getType().getId()==type.getId()).count();
                JPanel row=panel(new BorderLayout(0,5),"surface");row.add(label(type.getName()+"  •  "+n+" поз.",13,true,"text"),BorderLayout.NORTH);
                JProgressBar b=new JProgressBar(0,Math.max(1,cargos.size()));b.setValue((int)n); b.setPreferredSize(new Dimension(1,10));role(b,null,"primary");row.add(b,BorderLayout.CENTER);typeList.add(row);
            }
            JPanel typeWrap=panel(new BorderLayout(),"surface");typeWrap.add(typeList,BorderLayout.NORTH);
            JScrollPane typeScroll=new JScrollPane(typeWrap);typeScroll.setBorder(null);typeCard.add(typeScroll,BorderLayout.CENTER);middle.add(typeCard);
            middle.setPreferredSize(new Dimension(1,235));body.add(middle,BorderLayout.CENTER);
            JPanel recent=card(new BorderLayout(0,10));recent.add(label("Последние позиции по ID",17,true,"text"),BorderLayout.NORTH);
            DefaultTableModel model=new DefaultTableModel(new String[]{"ID","Название","Тип","Количество"},0){public boolean isCellEditable(int r,int c){return false;}};
            cargos.stream().sorted(java.util.Comparator.comparingInt(Cargo::getId).reversed()).limit(5).forEach(c->model.addRow(new Object[]{c.getId(),c.getName(),c.getType()==null?"":c.getType().getName(),c.getQuantity()}));
            JTable table=new JTable(model);table.setRowHeight(34);table.getTableHeader().setReorderingAllowed(false);table.setFillsViewportHeight(true);
            JScrollPane sp=new JScrollPane(table);sp.setBorder(null);sp.setPreferredSize(new Dimension(1,195));recent.add(sp,BorderLayout.CENTER);
            body.add(recent,BorderLayout.SOUTH);
            // На небольших экранах обзор прокручивается, а карточки не сжимаются.
            body.setPreferredSize(new Dimension(1, 650));
            JScrollPane overviewScroll = new JScrollPane(body,
                    JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
            overviewScroll.setBorder(null);
            overviewScroll.getVerticalScrollBar().setUnitIncrement(18);
            page.add(overviewScroll,BorderLayout.CENTER);
        } catch(Exception e) {
            log.error("Не удалось загрузить обзор склада", e);
            JPanel error=card(new BorderLayout());error.add(label("Не удалось загрузить обзор. Проверьте подключение к MySQL.",14,true,"danger"),BorderLayout.NORTH);page.add(error,BorderLayout.CENTER);
        }
        return page;
    }
    private JPanel metric(String title,int value,String note){
        JPanel p=card(new GridLayout(0,1,0,6));
        p.add(label(title,14,true,"primary"));p.add(label(String.valueOf(value),30,true,"text"));p.add(label(note,11,false,"muted"));return p;
    }
}
