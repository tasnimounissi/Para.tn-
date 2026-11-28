package com.paratn.professional.utils;

import com.paratn.professional.models.PreferredPeriod;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

/** Formatage des dates en français (jamais de texte de date écrit à la main ailleurs). */
public final class FrenchDates {

    private FrenchDates() {
    }

    private static String format(String pattern, Date date) {
        return new SimpleDateFormat(pattern, Locale.FRENCH).format(date);
    }

    /** 14 mai 2025 */
    public static String dayMonthYear(Date d) {
        return d == null ? "—" : format("d MMMM yyyy", d);
    }

    /** mercredi 14 mai 2025 (première lettre en majuscule) */
    public static String fullDate(Date d) {
        if (d == null) return "—";
        String s = format("EEEE d MMMM yyyy", d);
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** 09:30 */
    public static String time(Date d) {
        return d == null ? "" : format("HH:mm", d);
    }

    /** 14 mai 2025 à 09:30 */
    public static String dateTime(Date d) {
        return d == null ? "—" : format("d MMMM yyyy 'à' HH:mm", d);
    }

    /** Aujourd'hui, 13 mai 2025 / Hier / Demain, 14 mai 2025 / 14 mai 2025 */
    public static String relativeDay(Date d) {
        if (d == null) return "—";
        int diff = dayDifference(d);
        if (diff == 0) return "Aujourd’hui, " + dayMonthYear(d);
        if (diff == 1) return "Demain, " + dayMonthYear(d);
        if (diff == -1) return "Hier, " + dayMonthYear(d);
        return fullDate(d);
    }

    /** Il y a 18 min / Il y a 3 h / Hier à 16:45 / 12 mai 2025 */
    public static String ago(Date d) {
        if (d == null) return "";
        long diffMs = System.currentTimeMillis() - d.getTime();
        long minutes = diffMs / 60000L;
        if (minutes < 1) return "À l’instant";
        if (minutes < 60) return "Il y a " + minutes + " min";
        long hours = minutes / 60;
        if (hours < 24 && dayDifference(d) == 0) return "Il y a " + hours + " h";
        int days = -dayDifference(d);
        if (days == 1) return "Hier à " + time(d);
        if (days > 1 && days < 7) return "Il y a " + days + " jours";
        return dayMonthYear(d);
    }

    /** Heure du jour pour les bulles de chat : 10:15. */
    public static String chatTime(Date d) {
        return d == null ? "…" : time(d);
    }

    /** Libellé de période : Matin (ou vide). */
    public static String period(PreferredPeriod p) {
        return p == null ? "—" : p.getLabel();
    }

    /** Nombre de jours entre aujourd'hui (minuit) et la date : 0 = aujourd'hui, 1 = demain, -1 = hier. */
    private static int dayDifference(Date d) {
        Calendar a = Calendar.getInstance();
        a.set(Calendar.HOUR_OF_DAY, 0);
        a.set(Calendar.MINUTE, 0);
        a.set(Calendar.SECOND, 0);
        a.set(Calendar.MILLISECOND, 0);
        Calendar b = Calendar.getInstance();
        b.setTime(d);
        b.set(Calendar.HOUR_OF_DAY, 0);
        b.set(Calendar.MINUTE, 0);
        b.set(Calendar.SECOND, 0);
        b.set(Calendar.MILLISECOND, 0);
        long ms = b.getTimeInMillis() - a.getTimeInMillis();
        return (int) Math.round(ms / 86400000.0);
    }
}
