package com.quizgenerator.smartquiz.model;

import java.io.Serializable;
import java.util.List;

/**
 * ABSTRACTION + INHERITANCE: common data for every question type.
 * Subclasses decide how an answer is checked (POLYMORPHISM via isCorrect).
 * ENCAPSULATION: fields are private/final and exposed through getters.
 */
public abstract class Question implements Serializable {
    private final String text;
    private final String correctAnswer;
    private final String explanation;

    protected Question(String text, String correctAnswer, String explanation) {
        this.text = text;
        this.correctAnswer = correctAnswer;
        this.explanation = explanation;
    }

    public abstract String getType();                 // "MCQ", "FILL", "SHORT"
    public abstract boolean isCorrect(String answer); // each subclass has its own rule

    public List<String> getOptions() { return List.of(); }
    public String getText() { return text; }
    public String getCorrectAnswer() { return correctAnswer; }
    public String getExplanation() { return explanation; }

    /** Lower-case, strip punctuation and extra spaces so "Java!" equals "java". */
    protected static String normalize(String s) {
        return s == null ? "" : s.toLowerCase().replaceAll("[^a-z0-9 ]", "").replaceAll("\\s+", " ").trim();
    }
}
