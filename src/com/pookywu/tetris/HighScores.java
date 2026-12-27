package com.pookywu.tetris;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class HighScores {

    public static final class Record {
        public final int best;
        public final String at;

        public Record(int best, String at) {
            this.best = best;
            this.at = at;
        }
    }

    public static Record load(File file) {
        if (file == null || !file.isFile()) {
            return new Record(0, "");
        }

        try {
            String content = new String(readAll(file), StandardCharsets.UTF_8);
            content = content.replaceFirst("^\uFEFF", ""); // Remove BOM if present

            Pattern bestPattern = Pattern.compile("\"best\"\\s*:\\s*(-?\\d+)");
            Matcher bestMatcher = bestPattern.matcher(content);
            int best = bestMatcher.find() ? Integer.parseInt(bestMatcher.group(1)) : 0;
            best = Math.max(0, best);

            Pattern atPattern = Pattern.compile("\"at\"\\s*:\\s*\"([^\"]*)\"");
            Matcher atMatcher = atPattern.matcher(content);
            String at = atMatcher.find() ? atMatcher.group(1) : "";

            if (best > 0 && at.isEmpty()) {
                at = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date(file.lastModified()));
            }

            return best > 0 ? new Record(best, at) : new Record(0, "");
        } catch (Exception e) {
            return new Record(0, "");
        }
    }

    public static void save(File file, int best, String at) {
        if (file == null) {
            return;
        }

        int b = Math.max(0, best);
        String t = b > 0 && at != null ? at : "";

        // JSON escape
        t = t.replace("\\", "\\\\")
             .replace("\"", "\\\"")
             .replace("\n", "\\n")
             .replace("\r", "\\r")
             .replace("\t", "\\t");

        String json = "{\"best\":" + b + ",\"at\":\"" + t + "\"}";

        try {
            File parent = file.getParentFile();
            if (parent != null && !parent.exists()) {
                parent.mkdirs();
            }
            FileOutputStream out = new FileOutputStream(file);
            try {
                out.write(json.getBytes(StandardCharsets.UTF_8));
            } finally {
                out.close();
            }
        } catch (Exception e) {
            // Swallow all exceptions
        }
    }

    private static byte[] readAll(File file) throws IOException {
        FileInputStream in = new FileInputStream(file);
        try {
            ByteArrayOutputStream buf = new ByteArrayOutputStream();
            byte[] chunk = new byte[1024];
            int n;
            while ((n = in.read(chunk)) != -1) {
                buf.write(chunk, 0, n);
            }
            return buf.toByteArray();
        } finally {
            in.close();
        }
    }

    public static String nowStamp() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
    }
}
