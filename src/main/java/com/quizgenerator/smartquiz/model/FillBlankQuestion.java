package com.quizgenerator.smartquiz.model;

public class FillBlankQuestion extends Question {
    public FillBlankQuestion(String text, String correctAnswer, String explanation) {
        super(text, correctAnswer, explanation);
    }

    @Override public String getType() { return "FILL"; }
    @Override public boolean isCorrect(String answer) { return normalize(answer).equals(normalize(getCorrectAnswer())); }
}
