/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package gui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.Date;
import javax.swing.JSpinner;
import javax.swing.SpinnerDateModel;

public class DateUtil {
    public static Date toDate(LocalDateTime t) {
        return Date.from(t.atZone(ZoneId.systemDefault()).toInstant());
    }
    public static LocalDateTime toLdt(JSpinner sp) {
        return ((Date) sp.getValue()).toInstant().atZone(ZoneId.systemDefault())
                .toLocalDateTime().truncatedTo(ChronoUnit.MINUTES);
    }
    public static LocalDate toLocalDate(JSpinner sp) { return toLdt(sp).toLocalDate(); }

    public static void setupDateTime(JSpinner sp, LocalDateTime initial) {
        sp.setModel(new SpinnerDateModel());
        sp.setEditor(new JSpinner.DateEditor(sp, "yyyy-MM-dd HH:mm"));
        sp.setValue(toDate(initial));
    }
    public static void setupDate(JSpinner sp) {
        sp.setModel(new SpinnerDateModel());
        sp.setEditor(new JSpinner.DateEditor(sp, "yyyy-MM-dd"));
    }
    public static JSpinner newDateTimeSpinner(LocalDateTime initial) {
        JSpinner sp = new JSpinner();
        setupDateTime(sp, initial);
        return sp;
    }
    public static String fmt(LocalDateTime t) {
        return t == null ? "" : t.toString().replace('T', ' ');
    }
    
    public static String codeOf(String item) {
        return item.substring(0, item.indexOf(" - "));
    }

    public static String nameOf(String item) {
        return item.substring(item.indexOf(" - ") + 3);
    }
}