package com.quizgenerator.smartquiz.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Quiz implements Serializable {
    private final List<Question> questions;
    private final QuizConfig config;
    private final String notice; // e.g. "only 7 of 10 questions could be generated"

    public Quiz(List<Question> questions, QuizConfig config, String notice) {
        this.questions = new ArrayList<>(questions);
        this.config = config;
        this.notice = notice;
    }

    public List<Question> getQuestions() { return questions; }
    public QuizConfig getConfig() { return config; }
    public String getNotice() { return notice; }
    public int size() { return questions.size(); }
}
