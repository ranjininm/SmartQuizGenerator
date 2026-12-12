package com.quizgenerator.smartquiz.model;

import java.util.ArrayList;
import java.util.List;

public class McqQuestion extends Question {
    private final List<String> options;

    public McqQuestion(String text, String correctAnswer, List<String> options, String explanation) {
        super(text, correctAnswer, explanation);
        this.options = new ArrayList<>(options);
    }

    @Override public String getType() { return "MCQ"; }
    @Override public List<String> getOptions() { return options; }
    @Override public boolean isCorrect(String answer) { return normalize(answer).equals(normalize(getCorrectAnswer())); }
}
