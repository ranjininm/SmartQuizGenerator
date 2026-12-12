package com.quizgenerator.smartquiz.service;

import com.quizgenerator.smartquiz.exception.QuizException;
import com.quizgenerator.smartquiz.model.*;
import com.quizgenerator.smartquiz.model.QuizConfig.Difficulty;
import com.quizgenerator.smartquiz.util.TextProcessor;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Pattern;
import java.util.regex.Matcher;
import java.util.stream.Collectors;

/**
 * Rule-based question generation (no AI):
 *  1. Split the notes into sentences and keep "quiz-worthy" ones (6-35 words).
 *  2. Score words by frequency; the chosen keyword depends on difficulty
 *     (EASY = most frequent/core term, HARD = rarest term; HARD also prefers longer sentences).
 *  3. Blank the keyword -> Fill-in-the-blank; add 3 look-alike distractors -> MCQ;
 *     "X is/are Y" sentences -> Short answer "What is X?".
 */
@Service
public class QuizGenerator {
    private static final Pattern DEFINITION =
        Pattern.compile("^([A-Z][\\w\\- ]{1,50}?)\\s+(is|are|refers to|means|is defined as)\\s+(.{12,})$");
    private static final Set<String> PRONOUNS =
        Set.of("it", "this", "that", "these", "those", "they", "he", "she", "there", "which");

    private final Random random = new Random();

    private record Candidate(String sentence, String keyword) { }

    public Quiz generate(String fullText, Map<String, String> sections, QuizConfig cfg) throws QuizException {
        boolean useTopic = cfg.getTopic() != null && sections.containsKey(cfg.getTopic());
        String source = useTopic ? sections.get(cfg.getTopic()) : fullText;
        int n = cfg.getNumQuestions();

        // 1. quiz-worthy sentences
        List<String> sentences = TextProcessor.splitSentences(source).stream()
            .filter(s -> { int w = s.split("\\s+").length; return w >= 6 && w <= 35 && !s.endsWith("?"); })
            .distinct().collect(Collectors.toList());
        if (sentences.size() < 3) {
            throw new QuizException("Your notes don't contain enough suitable sentences"
                + (useTopic ? " under the topic \"" + cfg.getTopic() + "\"" : "")
                + " to build a quiz. Try a longer document or a different topic.");
        }

        // 2. order by difficulty (shuffle first so every attempt differs)
        Collections.shuffle(sentences, random);
        if (cfg.getDifficulty() == Difficulty.EASY) sentences.sort(Comparator.comparingInt(s -> s.split("\\s+").length));
        if (cfg.getDifficulty() == Difficulty.HARD) sentences.sort(Comparator.comparingInt((String s) -> s.split("\\s+").length).reversed());
        List<String> window = new ArrayList<>(sentences.subList(0, Math.min(sentences.size(), n * 3)));
        Collections.shuffle(window, random);

        // 3. one keyword per sentence
        Map<String, Integer> freq = TextProcessor.wordFrequency(source);
        Deque<Candidate> pool = new ArrayDeque<>();
        for (String s : window) {
            List<String> kws = TextProcessor.keywordsOf(s);
            if (kws.isEmpty()) continue;
            kws.sort((a, b) -> freq.getOrDefault(b, 0) - freq.getOrDefault(a, 0));
            int idx = switch (cfg.getDifficulty()) { case EASY -> 0; case MEDIUM -> kws.size() / 2; case HARD -> kws.size() - 1; };
            pool.add(new Candidate(s, kws.get(idx)));
        }
        List<String> distractorPool = new ArrayList<>(TextProcessor.wordFrequency(fullText).keySet());

        // 4. how many of each type
        int mcq = 0, fill = 0, shortQ = 0;
        switch (cfg.getQuestionType()) {
            case MCQ -> mcq = n;
            case FILL -> fill = n;
            case SHORT -> shortQ = n;
            default -> { fill = n / 3; shortQ = n / 3; mcq = n - fill - shortQ; }
        }

        List<Question> out = new ArrayList<>();

        // short answers: prefer definition sentences
        for (Iterator<Candidate> it = pool.iterator(); it.hasNext() && shortQ > 0; ) {
            Candidate c = it.next();
            Matcher m = DEFINITION.matcher(c.sentence().replaceAll("[.!?]$", ""));
            if (m.matches() && !PRONOUNS.contains(m.group(1).trim().split(" ")[0].toLowerCase())) {
                String verb = m.group(2).equals("are") ? "are" : "is";
                String subject = m.group(1).trim();
                if (subject.matches("^(An|A|The) .*")) subject = Character.toLowerCase(subject.charAt(0)) + subject.substring(1);
                out.add(new ShortAnswerQuestion("What " + verb + " " + subject + "?", m.group(3),
                        "From your notes: " + c.sentence()));
                it.remove();
                shortQ--;
            }
        }
        while (shortQ > 0 && !pool.isEmpty()) {
            Candidate c = pool.poll();
            out.add(new ShortAnswerQuestion("Explain what your notes say about \"" + c.keyword() + "\".",
                    c.sentence(), "From your notes: " + c.sentence()));
            shortQ--;
        }

        // MCQ + fill-in-the-blank (never reuse a keyword, so no duplicate questions)
        Set<String> usedKeywords = new HashSet<>();
        while (mcq + fill > 0 && !pool.isEmpty()) {
            Candidate c = pool.poll();
            if (!usedKeywords.add(c.keyword())) continue;
            String blanked = Pattern.compile("\\b" + Pattern.quote(c.keyword()) + "\\b", Pattern.CASE_INSENSITIVE)
                                    .matcher(c.sentence()).replaceFirst("_____");
            String why = "From your notes: " + c.sentence();
            boolean wantMcq = mcq > 0 && (fill == 0 || random.nextBoolean());
            List<String> options = wantMcq ? buildOptions(c, distractorPool, cfg.getDifficulty()) : List.of();
            if (wantMcq && !options.isEmpty()) {
                out.add(new McqQuestion("Choose the word that best completes the sentence:\n" + blanked,
                        c.keyword(), options, why));
                mcq--;
            } else {
                out.add(new FillBlankQuestion("Fill in the blank:\n" + blanked, c.keyword(), why));
                if (wantMcq) mcq--; else fill--;
            }
        }

        if (out.isEmpty()) throw new QuizException("No suitable questions could be generated from this material.");
        Collections.shuffle(out, random);
        String notice = out.size() < n
            ? "Your notes only had enough content for " + out.size() + " of the " + n + " questions you asked for." : null;
        return new Quiz(out, cfg, notice);
    }

    /** Correct answer + 3 distractors taken from other words in the notes; HARD picks words of similar length. */
    private List<String> buildOptions(Candidate c, List<String> pool, Difficulty d) {
        String lowerSentence = c.sentence().toLowerCase();
        List<String> distractors = pool.stream()
            .filter(w -> !w.equals(c.keyword()) && !lowerSentence.contains(w)).collect(Collectors.toList());
        Collections.shuffle(distractors, random);
        if (d == Difficulty.HARD) {
            distractors.sort(Comparator.comparingInt((String w) -> Math.abs(w.length() - c.keyword().length())));
        }
        if (distractors.size() < 3) return List.of();
        List<String> options = new ArrayList<>(distractors.subList(0, 3));
        options.add(c.keyword());
        Collections.shuffle(options, random);
        return options;
    }
}
