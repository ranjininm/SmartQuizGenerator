package com.quizgenerator.smartquiz.exception;

/** Checked exception for user-facing problems (bad file, not enough content). The message is shown in the UI. */
public class QuizException extends Exception {
    public QuizException(String message) { super(message); }
}
