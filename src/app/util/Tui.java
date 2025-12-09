package app.util;

import java.util.List;

/**
 * 간단한 콘솔 TUI 유틸.
 */
public final class Tui {
    private Tui() {}

    public static void clear(boolean skip) {
        if (skip) return;
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }

    public static void banner(String title) {
        String line = "┌" + "─".repeat(61) + "┐";
        System.out.println(line);
        System.out.printf("│ %-59s │%n", title);
        System.out.println("└" + "─".repeat(61) + "┘");
    }

    public static void table(String[] headers, int[] widths, List<String[]> rows) {
        printRow(headers, widths, true);
        printSeparator(widths);
        for (String[] row : rows) {
            printRow(row, widths, false);
        }
    }

    private static void printRow(String[] cols, int[] widths, boolean header) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < widths.length; i++) {
            String cell = i < cols.length ? cols[i] : "";
            sb.append(pad(cell, widths[i], header ? PadMode.CENTER : PadMode.RIGHT_CROP));
            sb.append(" │ ");
        }
        if (sb.length() >= 3) sb.setLength(sb.length() - 3);
        System.out.println(sb);
    }

    private static void printSeparator(int[] widths) {
        StringBuilder sb = new StringBuilder();
        for (int w : widths) {
            sb.append("─".repeat(Math.max(1, w))).append("───");
        }
        if (sb.length() >= 3) sb.setLength(sb.length() - 3);
        System.out.println(sb);
    }

    private enum PadMode { CENTER, RIGHT_CROP }

    private static String pad(String s, int width, PadMode mode) {
        if (s.length() > width) {
            if (width <= 3) return s.substring(0, width);
            return s.substring(0, width - 3) + "...";
        }
        int diff = width - s.length();
        return switch (mode) {
            case CENTER -> " ".repeat(diff / 2) + s + " ".repeat(diff - diff / 2);
            case RIGHT_CROP -> s + " ".repeat(diff);
        };
    }
}
