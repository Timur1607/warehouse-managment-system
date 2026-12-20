package warehouse.ui;

import com.formdev.flatlaf.FlatDarkLaf;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/** Единая палитра и оформление элементов Warehouse Pro. */
public final class WarehouseTheme {
    private static boolean dark;
    private WarehouseTheme() {}

    public static void install(boolean darkMode) {
        dark = darkMode;
        if (dark) FlatDarkLaf.setup(); else FlatLightLaf.setup();
        UIManager.put("defaultFont", new Font(Font.SANS_SERIF, Font.PLAIN, 14));
        UIManager.put("Button.arc", 12);
        UIManager.put("Component.arc", 12);
        UIManager.put("TextComponent.arc", 12);
        UIManager.put("Component.focusWidth", 1);
        UIManager.put("ScrollBar.width", 10);
        UIManager.put("Table.showHorizontalLines", true);
        UIManager.put("Table.showVerticalLines", false);
        UIManager.put("Table.gridColor", color("border"));
        UIManager.put("Table.background", color("surface"));
        UIManager.put("Table.foreground", color("text"));
        UIManager.put("Table.selectionBackground", color("soft"));
        UIManager.put("Table.selectionForeground", color("text"));
        UIManager.put("TableHeader.background", color("background"));
        UIManager.put("TableHeader.foreground", color("muted"));
    }

    public static boolean isDark() { return dark; }

    static Color color(String role) {
        return switch (role) {
            case "background" -> hex(dark ? "111524" : "F7F8FC");
            case "surface" -> hex(dark ? "1C2234" : "FFFFFF");
            case "text" -> hex(dark ? "EEF1FA" : "20263C");
            case "muted" -> hex(dark ? "A7B0C8" : "657087");
            case "border" -> hex(dark ? "31374B" : "E6E9F1");
            case "primary" -> hex(dark ? "8886FF" : "6669E9");
            case "soft" -> hex(dark ? "323055" : "F0EFFF");
            case "sidebar" -> hex(dark ? "111425" : "181D35");
            case "sidebarText" -> hex("B7BFD8");
            case "white" -> Color.WHITE;
            case "danger" -> hex(dark ? "FF9CA8" : "C83D55");
            default -> hex("FFFFFF");
        };
    }
    private static Color hex(String value) { return Color.decode("#" + value); }

    static void role(JComponent c, String bg, String fg) {
        c.putClientProperty("warehouse.bg", bg);
        c.putClientProperty("warehouse.fg", fg);
        apply(c);
    }
    private static void apply(JComponent c) {
        Object bg = c.getClientProperty("warehouse.bg");
        Object fg = c.getClientProperty("warehouse.fg");
        if (bg != null) c.setBackground(color(bg.toString()));
        if (fg != null) c.setForeground(color(fg.toString()));
        if (c instanceof JButton b && "primary".equals(bg)) {
            // Контрастный текст и в светлой, и в тёмной теме.
            b.setForeground(dark ? hex("111425") : Color.WHITE);
        }
    }
    static void refresh(Component component) {
        if (component instanceof JComponent c) apply(c);
        if (component instanceof Container container)
            for (Component child : container.getComponents()) refresh(child);
        component.repaint();
    }
    static JLabel label(String text, int size, boolean bold, String role) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, bold ? Font.BOLD : Font.PLAIN, size));
        role(label, null, role);
        return label;
    }
    static JPanel panel(LayoutManager layout, String bg) {
        JPanel p = new JPanel(layout);
        role(p, bg, null);
        return p;
    }
    static JButton button(String text, String kind) {
        JButton b = new JButton(text);
        b.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 13));
        b.setMargin(new Insets(9, 13, 9, 13));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        if ("primary".equals(kind)) role(b, "primary", "white");
        else if ("danger".equals(kind)) role(b, null, "danger");
        return b;
    }
    static JPanel card(LayoutManager layout) {
        JPanel p = new JPanel(layout) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(color("surface"));
                g2.fillRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
                g2.setColor(color("border"));
                g2.drawRoundRect(0, 0, getWidth()-1, getHeight()-1, 20, 20);
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(18, 18, 18, 18));
        return p;
    }
}
