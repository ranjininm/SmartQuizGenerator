package com.quizgenerator.smartquiz.controller;

import com.quizgenerator.smartquiz.exception.QuizException;
import com.quizgenerator.smartquiz.model.*;
import com.quizgenerator.smartquiz.service.QuizEvaluator;
import com.quizgenerator.smartquiz.service.QuizGenerator;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.*;
import java.util.stream.Collectors;

/** configure -> generate -> quiz -> submit -> results -> retake */
@Controller
public class QuizController {
    private final QuizGenerator generator;
    private final QuizEvaluator evaluator;

    public QuizController(QuizGenerator generator, QuizEvaluator evaluator) {
        this.generator = generator;
        this.evaluator = evaluator;
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> sections(HttpSession s) {
        Object o = s.getAttribute("sections");
        return o == null ? Map.of() : (Map<String, String>) o;
    }

    @GetMapping("/configure")
    public String configure(HttpSession s, Model m) {
        if (s.getAttribute("text") == null) return "redirect:/";
        m.addAttribute("fileName", s.getAttribute("fileName"));
        m.addAttribute("fileSize", s.getAttribute("fileSize"));
        m.addAttribute("topics", sections(s).keySet());
        return "configure";
    }

    @PostMapping("/generate")
    public String generate(@ModelAttribute QuizConfig config, HttpSession s, RedirectAttributes ra) {
        String text = (String) s.getAttribute("text");
        if (text == null) return "redirect:/";
        try {
            s.setAttribute("quiz", generator.generate(text, sections(s), config));
            s.removeAttribute("result");
            return "redirect:/quiz";
        } catch (QuizException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/configure";
        }
    }

    @GetMapping("/quiz")
    public String quiz(HttpSession s, Model m) {
        Quiz quiz = (Quiz) s.getAttribute("quiz");
        if (quiz == null) return "redirect:/configure";
        // The correct answers are deliberately NOT sent to the browser.
        List<Map<String, Object>> dto = quiz.getQuestions().stream()
            .map(q -> Map.<String, Object>of("type", q.getType(), "text", q.getText(), "options", q.getOptions()))
            .collect(Collectors.toList());
        m.addAttribute("questions", dto);
        m.addAttribute("notice", quiz.getNotice());
        return "quiz";
    }

    @PostMapping("/submit")
    public String submit(HttpServletRequest req, HttpSession s) {
        Quiz quiz = (Quiz) s.getAttribute("quiz");
        if (quiz == null) return "redirect:/configure";
        String[] raw = req.getParameterValues("answers");
        s.setAttribute("result", evaluator.evaluate(quiz, raw == null ? List.of() : Arrays.asList(raw)));
        return "redirect:/results";
    }

    @GetMapping("/results")
    public String results(HttpSession s, Model m) {
        Result result = (Result) s.getAttribute("result");
        if (result == null) return "redirect:/configure";
        m.addAttribute("result", result);
        return "results";
    }

    @PostMapping("/retake")
    public String retake(HttpSession s) {
        s.removeAttribute("result");
        return "redirect:/quiz";
    }
}
