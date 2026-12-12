package com.quizgenerator.smartquiz.util;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/** String-manipulation helpers: cleaning, topic detection, sentence splitting, keyword scoring. */
public final class TextProcessor {
    private TextProcessor() { }

    private static final Set<String> STOP_WORDS = new HashSet<>(Arrays.asList((
        "about above after again against because before being below between both could does doing during each every "
      + "from further have having here there their these those this that then than them they through under until very "
      + "what when where which while whose with would should other using used also into only over such same some more "
      + "most many much will your were been called known like often usually however therefore within without among "
      + "must just well first second third example following include includes including different various several"
    ).split(" ")));

    private static final Pattern WORD = Pattern.compile("[A-Za-z]{5,}");

    public static String clean(String raw) {
        return raw.replace("\uFEFF", "").replace("\r", "")
                  .replaceAll("[ \\t]+", " ").replaceAll("\\n{3,}", "\n\n").trim();
    }

    /** A heading is a short line without end punctuation that is numbered, ALL CAPS, ends with ':' or follows a blank line. */
    public static boolean isHeading(String t, boolean prevBlank) {
        if (t.isEmpty() || t.length() > 60 || t.matches("^[-•*].*") || t.matches(".*[.,;!?]$")) return false;
        if (t.split("\\s+").length > 8) return false;
        boolean caps = t.equals(t.toUpperCase()) && t.matches(".*[A-Z].*");
        boolean colon = t.endsWith(":");
        boolean numbered = t.matches("^\\d+(\\.\\d+)*[.)]?\\s+\\S.*");
        boolean startsOk = Character.isUpperCase(t.charAt(0)) || Character.isDigit(t.charAt(0));
        return caps || colon || numbered || (prevBlank && startsOk);
    }

    /** Splits notes into topic -> body. Sections with fewer than 2 sentences are ignored. */
    public static Map<String, String> extractSections(String text) {
        Map<String, List<String>> raw = new LinkedHashMap<>();
        String current = null;
        boolean prevBlank = true;
        for (String line : text.split("\n")) {
            String t = line.trim();
            if (t.isEmpty()) { prevBlank = true; continue; }
            if (isHeading(t, prevBlank)) {
                current = t.replaceFirst("^\\d+(\\.\\d+)*[.)]?\\s+", "").replaceAll(":$", "").trim();
                raw.putIfAbsent(current, new ArrayList<>());
            } else if (current != null) {
                raw.get(current).add(t);
            }
            prevBlank = false;
        }
        Map<String, String> sections = new LinkedHashMap<>();
        for (Map.Entry<String, List<String>> e : raw.entrySet()) {
            String body = String.join("\n", e.getValue());
            if (splitSentences(body).size() >= 2) sections.put(e.getKey(), body);
        }
        return sections;
    }

    /** Drops heading lines, re-joins wrapped lines, then splits on sentence-ending punctuation. */
    public static List<String> splitSentences(String text) {
        StringBuilder sb = new StringBuilder();
        boolean prevBlank = true;
        for (String line : text.split("\n")) {
            String t = line.trim();
            if (t.isEmpty()) { prevBlank = true; continue; }
            if (!isHeading(t, prevBlank)) sb.append(t.replaceFirst("^[-•*]\\s*", "")).append(' ');
            prevBlank = false;
        }
        return Arrays.stream(sb.toString().split("(?<=[.!?])\\s+(?=[A-Z0-9])"))
                     .map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.toList());
    }

    /** word -> how often it appears (lower-case, 5+ letters, no stop-words). */
    public static Map<String, Integer> wordFrequency(String text) {
        Map<String, Integer> freq = new HashMap<>();
        Matcher m = WORD.matcher(text);
        while (m.find()) {
            String w = m.group().toLowerCase();
            if (!STOP_WORDS.contains(w)) freq.merge(w, 1, Integer::sum);
        }
        return freq;
    }

    /** Distinct keywords of one sentence, in order of appearance. */
    public static List<String> keywordsOf(String sentence) {
        Set<String> out = new LinkedHashSet<>();
        Matcher m = WORD.matcher(sentence);
        while (m.find()) {
            String w = m.group().toLowerCase();
            if (!STOP_WORDS.contains(w)) out.add(w);
        }
        return new ArrayList<>(out);
    }

    /** Fraction of the expected answer's keywords that appear in the student's answer (0..1). */
    public static double overlapRatio(String expected, String given) {
        if (given == null || given.isBlank()) return 0;
        List<String> exp = keywordsOf(expected);
        String g = given.toLowerCase();
        if (exp.isEmpty()) return expected.trim().equalsIgnoreCase(given.trim()) ? 1 : 0;
        long hit = exp.stream().filter(g::contains).count();
        return (double) hit / exp.size();
    }
}
