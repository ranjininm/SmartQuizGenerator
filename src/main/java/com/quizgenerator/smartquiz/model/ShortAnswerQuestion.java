package com.quizgenerator.smartquiz.model;

import com.quizgenerator.smartquiz.util.TextProcessor;

/** Short answers are graded by keyword overlap with the expected answer (at least 40% of key terms). */
public class ShortAnswerQuestion extends Question {
    private static final double PASS_RATIO = 0.4;

    public ShortAnswerQuestion(String text, String correctAnswer, String explanation) {
        super(text, correctAnswer, explanation);
    }

    @Override public String getType() { return "SHORT"; }

    @Override
    public boolean isCorrect(String answer) {
        return TextProcessor.overlapRatio(getCorrectAnswer(), answer) >= PASS_RATIO;
    }
}
