package com.quizgenerator.smartquiz.model;

import java.io.Serializable;
import java.util.List;

/** Outcome of an attempt. Counts are derived from the review items using Java Streams. */
public class Result implements Serializable {
    /** One row of the review section. */
    public record ReviewItem(int number, Question question, String userAnswer, String status) implements Serializable { }

    private final List<ReviewItem> items;

    public Result(List<ReviewItem> items) { this.items = items; }

    public List<ReviewItem> getItems() { return items; }
    public int getTotal() { return items.size(); }
    public int getCorrect() { return count("CORRECT"); }
    public int getIncorrect() { return count("INCORRECT"); }
    public int getUnanswered() { return count("UNANSWERED"); }

    public double getPercentage() {
        return getTotal() == 0 ? 0 : Math.round(getCorrect() * 1000.0 / getTotal()) / 10.0;
    }

    public String getSummary() {
        double p = getPercentage();
        if (p >= 90) return "Outstanding! You have a very strong grasp of this material.";
        if (p >= 70) return "Great work. Review the missed questions and you'll be exam-ready.";
        if (p >= 50) return "Decent start. Revisit the highlighted notes and try again.";
        return "Keep going. Re-read your notes, then retake the quiz to track your progress.";
    }

    private int count(String status) {
        return (int) items.stream().filter(i -> i.status().equals(status)).count();
    }
}
