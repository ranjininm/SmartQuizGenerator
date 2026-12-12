package com.quizgenerator.smartquiz.controller;

import com.quizgenerator.smartquiz.exception.QuizException;
import com.quizgenerator.smartquiz.service.FileHandler;
import com.quizgenerator.smartquiz.util.TextProcessor;
import jakarta.servlet.http.HttpSession;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/** Landing page + file upload. Extracted text is kept in the user's HTTP session. */
@Controller
public class HomeController {
    private final FileHandler fileHandler;

    public HomeController(FileHandler fileHandler) { this.fileHandler = fileHandler; }

    @GetMapping("/")
    public String home(HttpSession session) {
        session.invalidate(); // visiting home = start fresh
        return "index";
    }

    @PostMapping("/upload")
    public String upload(@RequestParam("file") MultipartFile file, HttpSession session, RedirectAttributes ra) {
        try {
            String text = fileHandler.extractText(file);
            session.setAttribute("text", text);
            session.setAttribute("sections", TextProcessor.extractSections(text));
            session.setAttribute("fileName", file.getOriginalFilename());
            session.setAttribute("fileSize", FileHandler.formatSize(file.getSize()));
            session.removeAttribute("quiz");
            session.removeAttribute("result");
            return "redirect:/configure";
        } catch (QuizException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/upload-error";
        }
    }

    /** Shows the landing page again with the flash error (home() would clear the session). */
    @GetMapping("/upload-error")
    public String uploadError() { return "index"; }

    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public String tooBig(RedirectAttributes ra) {
        ra.addFlashAttribute("error", "That file is larger than 10 MB. Please upload a smaller file.");
        return "redirect:/upload-error";
    }
}
