package warehouse.ui;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.*;

/** Векторные иконки, нарисованные средствами Java2D. */
final class NavIcon implements Icon {
    private final String kind;
    NavIcon(String kind) { this.kind = kind; }
    public int getIconWidth() { return 20; }
    public int getIconHeight() { return 20; }
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D p = (Graphics2D) g.create();
        p.translate(x, y);
        p.setColor(c.getForeground());
        p.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        p.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        switch (kind) {
            case "Обзор" -> { for (int i=0;i<4;i++) p.drawRoundRect(2+(i%2)*9,2+(i/2)*9,7,7,2,2); }
            case "Грузы" -> { p.drawPolygon(new int[]{10,18,18,10,2,2},new int[]{1,5,15,19,15,5},6); p.drawLine(2,5,10,9); p.drawLine(18,5,10,9); p.drawLine(10,9,10,19); }
            case "Компании" -> { p.drawRoundRect(4,2,12,16,2,2); for(int i=6;i<=14;i+=4){p.drawLine(7,i,8,i);p.drawLine(12,i,13,i);} }
            case "Договоры" -> { p.drawRoundRect(4,2,12,16,2,2); for(int i=6;i<=14;i+=4)p.drawLine(7,i,13,i); }
            case "Помещения" -> { p.drawPolygon(new int[]{2,10,18,18,2},new int[]{8,2,8,18,18},5); p.drawRect(7,11,6,7); }
            case "Стеллажи" -> { p.drawRect(3,2,14,16);p.drawLine(3,8,17,8);p.drawLine(3,13,17,13); }
            case "Типы грузов" -> { p.drawPolygon(new int[]{2,11,18,18,9,2},new int[]{2,2,9,12,19,12},6);p.drawOval(5,5,3,3); }
            default -> { p.draw(new Ellipse2D.Double(3,3,14,14)); p.drawLine(10,1,10,19); }
        }
        p.dispose();
    }
}
