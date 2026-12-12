package com.quizgenerator.smartquiz.service;

import com.quizgenerator.smartquiz.exception.QuizException;
import com.quizgenerator.smartquiz.util.TextProcessor;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/** FILE HANDLING: validates an upload and extracts its text (PDF via PDFBox, TXT via plain read). */
@Service
public class FileHandler {

    public String extractText(MultipartFile file) throws QuizException {
        if (file == null || file.isEmpty()) {
            throw new QuizException("The file is empty. Please choose a PDF or TXT file that has content.");
        }
        String name = file.getOriginalFilename() == null ? "" : file.getOriginalFilename().toLowerCase();
        String text;
        try {
            if (name.endsWith(".pdf")) {
                try (PDDocument doc = Loader.loadPDF(file.getBytes())) {
                    text = new PDFTextStripper().getText(doc);
                }
            } else if (name.endsWith(".txt")) {
                text = new String(file.getBytes(), StandardCharsets.UTF_8);
            } else {
                throw new QuizException("Unsupported file type. Please upload a .pdf or .txt file.");
            }
        } catch (IOException e) {
            throw new QuizException("The file could not be read. It may be corrupted or password-protected.");
        }
        text = TextProcessor.clean(text);
        if (text.length() < 50) {
            throw new QuizException("Not enough readable text was found. Scanned (image-only) PDFs are not supported.");
        }
        return text;
    }

    /** 1536 -> "1.5 KB" */
    public static String formatSize(long bytes) {
        if (bytes < 1024) return bytes + " B";
        if (bytes < 1024 * 1024) return String.format("%.1f KB", bytes / 1024.0);
        return String.format("%.1f MB", bytes / (1024.0 * 1024.0));
    }
}
