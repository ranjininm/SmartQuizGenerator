package com.quizgenerator.smartquiz.service;

import com.quizgenerator.smartquiz.model.Question;
import com.quizgenerator.smartquiz.model.Quiz;
import com.quizgenerator.smartquiz.model.Result;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/** Marks each answer. Polymorphism: question.isCorrect() runs the rule of the actual question subclass. */
@Service
public class QuizEvaluator {
    public Result evaluate(Quiz quiz, List<String> answers) {
        List<Result.ReviewItem> items = new ArrayList<>();
        for (int i = 0; i < quiz.size(); i++) {
            Question q = quiz.getQuestions().get(i);
            String given = i < answers.size() && answers.get(i) != null ? answers.get(i).trim() : "";
            String status;
            if (given.isEmpty()) status = "UNANSWERED";
            else if (q.isCorrect(given)) status = "CORRECT";
            else status = "INCORRECT";
            items.add(new Result.ReviewItem(i + 1, q, given, status));
        }
        return new Result(items);
    }
}
