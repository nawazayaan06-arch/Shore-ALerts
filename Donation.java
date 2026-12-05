package shore.alerts;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads payment messages. No Minecraft code in here. */
public record Donation(String name, double amount) {
    public static final String DEFAULT_PATTERN =
        "^(?<name>\\.?[A-Za-z0-9_]{3,16}) (?:has )?(?:paid|sent) you \\$?(?<amount>[0-9][0-9,]*(?:\\.[0-9]+)?) ?(?<suffix>[KMBT])?[.!]?$";

    public static Pattern compile(String regex) {
        return Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
    }

    public static Donation parse(Pattern pattern, String message) {
        Matcher m = pattern.matcher(message.replaceAll("§.", "").trim());
        if (!m.find()) return null;
        double value = number(m.group("amount") + (m.group("suffix") == null ? "" : m.group("suffix")));
        return value > 0 ? new Donation(m.group("name"), value) : null;
    }

    /** "10m", "1.5B", "$10,000,000" to a number; -1 if unreadable. */
    public static double number(String text) {
        String s = text.replace(",", "").replace("$", "").trim().toUpperCase(Locale.ROOT);
        if (s.isEmpty()) return -1;
        int i = "KMBT".indexOf(s.charAt(s.length() - 1));
        double mult = i < 0 ? 1 : Math.pow(1000, i + 1);
        if (i >= 0) s = s.substring(0, s.length() - 1);
        try { return Double.parseDouble(s) * mult; } catch (NumberFormatException e) { return -1; }
    }

    /** 0 = no alert, 1 = 10M, 2 = 100M, 3 = 1B, 4 = 10B (God of Shore SMP). */
    public int tier() {
        if (amount >= 1e10) return 4;
        if (amount >= 1e9) return 3;
        if (amount >= 1e8) return 2;
        return amount >= 1e7 ? 1 : 0;
    }

    public String pretty() {
        String[] units = {"", "K", "M", "B", "T"};
        double v = amount;
        int i = 0;
        while (v >= 1000 && i < 4) { v /= 1000; i++; }
        String n = String.format(Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", "");
        return "$" + n + units[i];
    }
}
