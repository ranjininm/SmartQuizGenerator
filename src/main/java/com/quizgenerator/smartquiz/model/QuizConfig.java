package com.quizgenerator.smartquiz.model;

import java.io.Serializable;

/** The student's choices from the configuration page (bound automatically by Spring from the form). */
public class QuizConfig implements Serializable {
    public enum Difficulty { EASY, MEDIUM, HARD }
    public enum QuestionType { MCQ, FILL, SHORT, MIXED }

    private String topic;                       // null/blank = whole document
    private int numQuestions = 10;
    private Difficulty difficulty = Difficulty.MEDIUM;
    private QuestionType questionType = QuestionType.MIXED;

    public QuizConfig() { }

    public String getTopic() { return topic; }
    public void setTopic(String topic) { this.topic = topic; }
    public int getNumQuestions() { return numQuestions; }
    /** Clamp to 1..50 so a bad value can never break generation. */
    public void setNumQuestions(int n) { this.numQuestions = Math.max(1, Math.min(50, n)); }
    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty d) { this.difficulty = d; }
    public QuestionType getQuestionType() { return questionType; }
    public void setQuestionType(QuestionType t) { this.questionType = t; }
}
