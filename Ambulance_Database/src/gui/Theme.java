package gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.util.Arrays;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.UIManager;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

public final class Theme {

    private Theme() {}

    public static final int BASE_WIDTH = 1100;
    public static final int BASE_HEIGHT = 700;

    public static final int MIN_WIDTH = 1000;
    public static final int MIN_HEIGHT = 625;

    public static final boolean LOCK_ASPECT_RATIO = false;
    public static final boolean SCALE_WITH_WINDOW = false;

    public static final float MIN_SCALE = 0.85f;
    public static final float MAX_SCALE = 1.5f;

    public static final String FONT_FAMILY = pickFont(
            "Segoe UI", "Helvetica Neue", "Inter", "SF Pro Text", "Roboto", "Dialog");

    public static final int FONT_SIZE = 14;
    public static final int TITLE_SIZE = 26;
    public static final int SUBTITLE_SIZE = 16;
    public static final int SMALL_SIZE = 12;

    public static final int ROW_HEIGHT = 34;

    public static final Color BACKGROUND = new Color(0xF3F4F6);
    public static final Color CARD_BG = new Color(0xFFFFFF);
    public static final Color HEADER_BG  = new Color(0x1B2A41);
    public static final Color HEADER_FG  = Color.WHITE;
    public static final Color ZEBRA = new Color(0xFAFAFB);

    public static final Color PRIMARY = new Color(0xC8102E);
    public static final Color PRIMARY_HOVER = new Color(0xA30D26);
    public static final Color ACCENT     = new Color(0xC8102E);   
    public static final Color SELECTION  = new Color(0xFDE8EB);

    public static final Color NAVY = new Color(0x1B2A3A);
    public static final Color NAVY_HOVER = new Color(0x2A3E54);

    public static final Color TEXT = new Color(0x1F2933);
    public static final Color MUTED = new Color(0x6B7785);
    public static final Color WHITE = new Color(0xFFFFFF);

    public static final Color SUCCESS = new Color(0x1E8E5A);
    public static final Color WARNING = new Color(0xD98A00);
    public static final Color INFO = new Color(0x2563EB);
    public static final Color ERROR = new Color(0xB3261E);
    public static final Color REQUIRED   = new Color(0xC8102E);

    public static final Color DISABLED_BG = new Color(0xC9CED6);
    public static final Color BORDER = new Color(0xDDE1E6);
    public static final Color GRID = new Color(0xE9ECF0);

    private static final String BASE_KEY = "theme.baseSize";
    private static final String VARIANT_KEY = "theme.variant";
    
    public static final Color DISABLED_FIELD = new Color(0xECEEF1);

    private static float scale = 1f;

    public static float scale() {
        return scale;
    }

    public static int scaled(int px) {
        return Math.round(px * scale);
    }

    private static String pickFont(String... candidates) {
        try {
            String[] installed = GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getAvailableFontFamilyNames();
            for (String c : candidates) {
                if (Arrays.asList(installed).contains(c)) return c;
            }
        } catch (Exception ignored) { }
        return "Dialog";
    }

    public static void initialize() {

        UIManager.put("Panel.background", BACKGROUND);

        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Label.font", new Font(FONT_FAMILY, Font.PLAIN, FONT_SIZE));

        UIManager.put("Button.font", new Font(FONT_FAMILY, Font.BOLD, FONT_SIZE));
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));

        UIManager.put("TextField.font", new Font(FONT_FAMILY, Font.PLAIN, FONT_SIZE));
        UIManager.put("TextField.background", WHITE);
        UIManager.put("TextField.foreground", TEXT);
        UIManager.put("TextField.caretForeground", PRIMARY);
        UIManager.put("TextField.selectionBackground", SELECTION);
        UIManager.put("TextField.selectionForeground", TEXT);

        UIManager.put("TextArea.selectionBackground", SELECTION);
        UIManager.put("TextArea.selectionForeground", TEXT);

        UIManager.put("PasswordField.background", WHITE);
        UIManager.put("PasswordField.foreground", TEXT);

        UIManager.put("ComboBox.font", new Font(FONT_FAMILY, Font.PLAIN, FONT_SIZE));
        UIManager.put("ComboBox.background", WHITE);
        UIManager.put("ComboBox.foreground", TEXT);
        UIManager.put("ComboBox.selectionBackground", SELECTION);
        UIManager.put("ComboBox.selectionForeground", TEXT);

        UIManager.put("Table.font", new Font(FONT_FAMILY, Font.PLAIN, FONT_SIZE));
        UIManager.put("Table.background", WHITE);
        UIManager.put("Table.foreground", TEXT);
        UIManager.put("Table.selectionBackground", SELECTION);
        UIManager.put("Table.selectionForeground", TEXT);

        UIManager.put("TableHeader.background", NAVY);
        UIManager.put("TableHeader.foreground", WHITE);

        UIManager.put("TabbedPane.font", new Font(FONT_FAMILY, Font.BOLD, FONT_SIZE));
        UIManager.put("TabbedPane.selected", WHITE);
        UIManager.put("TabbedPane.contentAreaColor", BACKGROUND);
        UIManager.put("TabbedPane.selectedForeground", PRIMARY);

        UIManager.put("ScrollPane.background", BACKGROUND);
        UIManager.put("OptionPane.background", BACKGROUND);
        UIManager.put("OptionPane.messageForeground", TEXT);

        UIManager.put("ToolTip.background", NAVY);
        UIManager.put("ToolTip.foreground", WHITE);
        
        styleDialog();
    }

    public static void setupWindow(JFrame f) {

        initialize();

        f.setResizable(false);
        f.getContentPane().setPreferredSize(new Dimension(BASE_WIDTH, BASE_HEIGHT));
        f.pack();
        f.setLocationRelativeTo(null);

        style(f.getContentPane());
    }

    public static void style(Container root) {
        walk(root, scale, true);
    }

    private static void rescale(Container root, float s) {
        scale = s;
        walk(root, s, false);
    }

    private static void walk(Component c, float s, boolean first) {

        if (c instanceof JComponent) {

            JComponent jc = (JComponent) c;

            Float base = (Float) jc.getClientProperty(BASE_KEY);

            if (base == null) {
                base = (float) FONT_SIZE;
                jc.putClientProperty(BASE_KEY, base);
            }

            Font oldFont = jc.getFont();

            int fontStyle = oldFont == null
                    ? Font.PLAIN
                    : oldFont.getStyle();

            jc.setFont(new Font(
                    FONT_FAMILY,
                    fontStyle,
                    Math.max(1, Math.round(base * s))
            ));

            if (first && jc instanceof JPanel && !Boolean.TRUE.equals(jc.getClientProperty("theme.keepBg")))
                jc.setBackground(BACKGROUND);

            if (jc instanceof JButton
                    && (jc.getParent() instanceof JComboBox
                        || jc.getParent() instanceof JSpinner)) {
                jc.setBackground(HEADER_BG);
                jc.setForeground(TEXT);
                jc.setBorder(BorderFactory.createMatteBorder(0, 1, 0, 0, BORDER));
            } else if (jc instanceof JButton) {
                styleButton((JButton) jc, s);
            } else if (jc instanceof JTextField) {
                styleTextField((JTextField) jc, s);
            } else if (jc instanceof JComboBox) {
                styleComboBox((JComboBox<?>) jc, s);
            } else if (jc instanceof JTable) {
                styleTable((JTable) jc, s);
            } else if (jc instanceof JScrollPane) {
                styleScrollPane((JScrollPane) jc);
            } else if (jc instanceof JTextArea
                    || jc instanceof JTextPane) {

                jc.setBackground(WHITE);
                jc.setForeground(TEXT);

                jc.setBorder(BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER),
                        BorderFactory.createEmptyBorder(8, 10, 8, 10)
                ));

            } else if (jc instanceof JSpinner) {
                jc.setBackground(WHITE);
                jc.setForeground(TEXT);
            }
        }

        if (c instanceof Container) {
            for (Component child : ((Container) c).getComponents()) {
                walk(child, s, first);
            }
        }
    }

    public static void secondary(JButton b) {
        b.putClientProperty(VARIANT_KEY, "secondary");
        styleButton(b, scale);
    }

    public static void danger(JButton b) {
        b.putClientProperty(VARIANT_KEY, "danger");
        styleButton(b, scale);
    }

    private static Color baseColor(JButton b) {
        Object v = b.getClientProperty(VARIANT_KEY);
        if ("secondary".equals(v)) return NAVY;
        if ("danger".equals(v)) return ERROR;
        return PRIMARY;
    }

    private static Color hoverColor(JButton b) {
        Object v = b.getClientProperty(VARIANT_KEY);
        if ("secondary".equals(v)) return NAVY_HOVER;
        if ("danger".equals(v)) return ERROR.darker();
        return PRIMARY_HOVER;
    }

    private static Color restingColor(JButton b) {
        return b.isEnabled() ? baseColor(b) : DISABLED_BG;
    }

    public static void styleButton(JButton b) {
        styleButton(b, scale);
    }

    private static void styleButton(JButton b, float s) {

        if (b.getUI().getClass() != javax.swing.plaf.basic.BasicButtonUI.class) {
            b.setUI(new javax.swing.plaf.basic.BasicButtonUI());
        }

        b.setBackground(restingColor(b));
        b.setForeground(b.isEnabled() ? WHITE : MUTED);

        b.setFont(new Font(
                FONT_FAMILY,
                Font.BOLD,
                Math.round(FONT_SIZE * s)
        ));

        b.setFocusPainted(false);
        b.setBorderPainted(false);
        b.setContentAreaFilled(true);
        b.setOpaque(true);
        b.setRolloverEnabled(true);

        b.setMargin(new Insets(0, 0, 0, 0));

        b.setBorder(BorderFactory.createEmptyBorder(
                scaled(9), scaled(20), scaled(9), scaled(20)
        ));

        b.setCursor(new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR));

        if (b.getClientProperty("theme.hoverInstalled") == null) {

            b.addMouseListener(new java.awt.event.MouseAdapter() {

                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    if (b.isEnabled()) b.setBackground(hoverColor(b));
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    b.setBackground(restingColor(b));
                }

                @Override
                public void mousePressed(java.awt.event.MouseEvent e) {
                    if (b.isEnabled()) b.setBackground(hoverColor(b).darker());
                }

                @Override
                public void mouseReleased(java.awt.event.MouseEvent e) {
                    if (b.isEnabled()) {
                        b.setBackground(
                                b.contains(e.getPoint())
                                ? hoverColor(b)
                                : baseColor(b)
                        );
                    }
                }
            });

            b.addPropertyChangeListener("enabled", e -> {
                b.setBackground(restingColor(b));
                b.setForeground(b.isEnabled() ? WHITE : MUTED);
            });

            b.putClientProperty("theme.hoverInstalled", Boolean.TRUE);
        }
    }

    public static void styleTextField(JTextField field) {
        styleTextField(field, scale);
    }

    private static void styleTextField(JTextField field, float s) {

        field.setBackground(field.isEnabled() ? WHITE : DISABLED_FIELD);
        field.setDisabledTextColor(MUTED);
        if (field.getClientProperty("theme.enabledListener") == null) {
            field.addPropertyChangeListener("enabled",
                    e -> field.setBackground(field.isEnabled() ? WHITE : DISABLED_FIELD));
            field.putClientProperty("theme.enabledListener", Boolean.TRUE);
        }
        field.setForeground(TEXT);
        field.setCaretColor(PRIMARY);
        field.setSelectionColor(SELECTION);
        field.setSelectedTextColor(TEXT);

        field.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER),
                BorderFactory.createEmptyBorder(
                        scaled(6), scaled(10), scaled(6), scaled(10)
                )
        ));
    }

    public static void styleComboBox(JComboBox<?> combo) {
        styleComboBox(combo, scale);
    }

    private static void styleComboBox(JComboBox<?> combo, float s) {

        combo.setBackground(WHITE);
        combo.setForeground(TEXT);

        combo.setFont(new Font(
                FONT_FAMILY,
                Font.PLAIN,
                Math.round(FONT_SIZE * s)
        ));

        combo.setBorder(BorderFactory.createLineBorder(BORDER));
    }

    private static final class MonitorRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable t, Object value,
                boolean selected, boolean focus, int row, int col) {

            super.getTableCellRendererComponent(t, value, selected, false, row, col);

            setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

            if (selected) {
                setBackground(SELECTION);
                setForeground(TEXT);
            } else {
                setBackground(row % 2 == 0 ? WHITE : ZEBRA);
                Color status = value == null ? null : statusColor(value.toString());
                setForeground(status != null ? status : TEXT);
            }

            setFont(t.getFont().deriveFont(
                    !selected && value != null && statusColor(value.toString()) != null
                            ? Font.BOLD : Font.PLAIN));
            return this;
        }
    }

    public static Color statusColor(String text) {
        if (text == null) return null;
        switch (text.trim().toLowerCase()) {
            case "available":
            case "completed":
            case "done":
            case "active":
                return SUCCESS;
            case "pending":
            case "en route":
            case "ongoing":
            case "in progress":
            case "inservice":
                return WARNING;
            case "reserved":
            case "scheduled":
            case "confirmed":
            case "accepted":
                return INFO;
            case "cancelled":
            case "canceled":
            case "unavailable":
            case "critical":
            case "overdue":
                return ERROR;
            default:
                return null;
        }
    }

    private static void styleTable(JTable t, float s) {

        t.setRowHeight(Math.round(ROW_HEIGHT * s));

        t.setBackground(WHITE);
        t.getTableHeader().setForeground(HEADER_FG);
        t.setForeground(TEXT);

        t.setSelectionBackground(SELECTION);
        t.setSelectionForeground(TEXT);

        t.setGridColor(GRID);
        t.setShowVerticalLines(false);
        t.setShowHorizontalLines(true);
        t.setFillsViewportHeight(true);

        t.setAutoResizeMode(JTable.AUTO_RESIZE_SUBSEQUENT_COLUMNS);

        t.setIntercellSpacing(new Dimension(0, 1));

        t.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);

        if (t.getRowSorter() == null && t.getModel() != null) {
            javax.swing.table.TableRowSorter<javax.swing.table.TableModel> sorter
                    = new javax.swing.table.TableRowSorter<>(t.getModel());
            for (int i = 0; i < t.getColumnCount(); i++) {
                String name = String.valueOf(t.getColumnName(i)).toUpperCase();
                if (name.equals("CAP") || name.equals("COUNT")) // numeric columns sort as numbers
                {
                    sorter.setComparator(i, (java.util.Comparator<Object>) (a, b)
                            -> Integer.compare(Integer.parseInt(String.valueOf(a)), Integer.parseInt(String.valueOf(b))));
                }
            }
            t.setRowSorter(sorter);
        }

        JTableHeader header = t.getTableHeader();

        if (header != null) {

            header.setBackground(NAVY);
            header.setForeground(WHITE);

            header.setFont(new Font(
                    FONT_FAMILY,
                    Font.BOLD,
                    Math.round(FONT_SIZE * s)
            ));

            header.setReorderingAllowed(false);

            header.setDefaultRenderer(new DefaultTableCellRenderer() {
                @Override
                public Component getTableCellRendererComponent(JTable tbl, Object v,
                        boolean sel, boolean foc, int r, int c) {
                    String arrow = "";
                    if (tbl.getRowSorter() != null) {
                        for (javax.swing.RowSorter.SortKey k : tbl.getRowSorter().getSortKeys()) {
                            if (k.getColumn() == tbl.convertColumnIndexToModel(c)) {
                                arrow = k.getSortOrder() == javax.swing.SortOrder.ASCENDING ? "  \u25B2" : "  \u25BC";
                            }
                        }
                    }
                    super.getTableCellRendererComponent(tbl, String.valueOf(v) + arrow, false, false, r, c);
                    setBackground(NAVY);
                    setForeground(WHITE);
                    setFont(tbl.getTableHeader().getFont());
                    setBorder(BorderFactory.createCompoundBorder(
                            BorderFactory.createMatteBorder(0, 0, 3, 0, PRIMARY),
                            BorderFactory.createEmptyBorder(0, 12, 0, 12)));
                    return this;
                }
            });

            header.setPreferredSize(new Dimension(
                    header.getPreferredSize().width,
                    Math.round(40 * s)
            ));
        }
    }

    private static void styleScrollPane(JScrollPane scroll) {

        scroll.setBackground(BACKGROUND);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
    }

    public static void title(JLabel label) {

        label.setFont(new Font(
                FONT_FAMILY,
                Font.BOLD,
                scaled(TITLE_SIZE)
        ));

        label.setForeground(NAVY);
    }

    public static void subtitle(JLabel label) {

        label.setFont(new Font(
                FONT_FAMILY,
                Font.BOLD,
                scaled(SUBTITLE_SIZE)
        ));

        label.setForeground(TEXT);
    }

    public static void muted(JLabel label) {
        label.setForeground(MUTED);
    }

    public static void required(JLabel... labels) {

        for (JLabel label : labels) {
            if (!label.getText().endsWith(" *")) {
                label.setText(label.getText() + " *");
            }
            label.setForeground(REQUIRED);
        }
    }

    public static void card(JPanel panel) {

        panel.setBackground(CARD_BG);

        panel.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createLineBorder(BORDER),
                        BorderFactory.createMatteBorder(3, 0, 0, 0, PRIMARY)),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
    }

    public static void primaryPanel(JPanel panel) {
        panel.setBackground(PRIMARY);
    }

    public static void softPanel(JPanel panel) {
        panel.setBackground(HEADER_BG);
    }

    public static void consolePanel(JPanel panel) {
        panel.setBackground(NAVY);
    }
    
    public static void styleDialog() {

        UIManager.put("OptionPane.background", CARD_BG);
        UIManager.put("OptionPane.messageBackground", CARD_BG);
        UIManager.put("OptionPane.messageForeground", TEXT);
        UIManager.put("OptionPane.foreground", TEXT);
        UIManager.put("OptionPane.buttonFont",
                new Font(FONT_FAMILY, Font.BOLD, FONT_SIZE));
        UIManager.put("OptionPane.messageFont",
                new Font(FONT_FAMILY, Font.PLAIN, FONT_SIZE));

        UIManager.put("Button.background", PRIMARY);
        UIManager.put("Button.foreground", WHITE);
        UIManager.put("Button.font",
                new Font(FONT_FAMILY, Font.BOLD, FONT_SIZE));
        UIManager.put("Button.focus", new Color(0, 0, 0, 0));
    }
}