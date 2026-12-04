package com.invoiceiq.util;

import net.sourceforge.tess4j.Tesseract;
import net.sourceforge.tess4j.TesseractException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.rendering.PDFRenderer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/**
 * Handles OCR text extraction from PDF and image files using Tess4J.
 */
@Component
public class OcrService {

    private static final Logger log = LoggerFactory.getLogger(OcrService.class);

    @Value("${tesseract.datapath}")
    private String tessDataPath;

    @Value("${tesseract.language}")
    private String tessLanguage;

    /**
     * Extracts raw text from a file (PDF or image).
     */
    public String extractText(File file) {
        String name = file.getName().toLowerCase();
        try {
            if (name.endsWith(".pdf")) {
                return extractFromPdf(file);
            } else {
                return extractFromImage(file);
            }
        } catch (Exception e) {
            log.error("OCR extraction failed for {}: {}", file.getName(), e.getMessage());
            return "";
        }
    }

    /** Renders each PDF page to an image and runs OCR on it. */
    private String extractFromPdf(File file) throws IOException, TesseractException {
        StringBuilder sb = new StringBuilder();
        try (PDDocument doc = Loader.loadPDF(file)) {
            PDFRenderer renderer = new PDFRenderer(doc);
            Tesseract tess = buildTesseract();
            for (int i = 0; i < doc.getNumberOfPages(); i++) {
                BufferedImage img = renderer.renderImageWithDPI(i, 300);
                sb.append(tess.doOCR(img)).append("\n");
            }
        }
        return sb.toString();
    }

    /** Runs OCR directly on an image file. */
    private String extractFromImage(File file) throws TesseractException {
        return buildTesseract().doOCR(file);
    }

    private Tesseract buildTesseract() {
        Tesseract tess = new Tesseract();
        tess.setDatapath(tessDataPath);
        tess.setLanguage(tessLanguage);
        return tess;
    }
}
