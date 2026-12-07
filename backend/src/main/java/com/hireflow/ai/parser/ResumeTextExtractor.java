package com.hireflow.ai.parser;

import com.hireflow.exception.BadRequestException;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Component;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;

import javax.xml.XMLConstants;
import javax.xml.parsers.DocumentBuilderFactory;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Extracts plain text from PDF and DOCX byte streams safely with XXE protection and malformed-file guards.
 */
@Component
public class ResumeTextExtractor {

    private static final int MAX_EXTRACTED_CHARS = 50_000;

    public String extractText(byte[] bytes, String contentType, String filename) {
        if (bytes == null || bytes.length == 0) {
            throw new BadRequestException("Resume document is empty");
        }
        boolean isPdf = isPdf(contentType, filename);
        boolean isDocx = isDocx(contentType, filename);
        if (!isPdf && !isDocx) {
            throw new BadRequestException("Only PDF and DOCX documents can be parsed");
        }

        String text = isPdf ? extractPdf(bytes) : extractDocx(bytes);
        if (text.length() > MAX_EXTRACTED_CHARS) {
            text = text.substring(0, MAX_EXTRACTED_CHARS);
        }
        return text.trim();
    }

    private String extractPdf(byte[] bytes) {
        try (PDDocument document = Loader.loadPDF(bytes)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (IOException ex) {
            throw new BadRequestException("Malformed or unreadable PDF document");
        }
    }

    private String extractDocx(byte[] bytes) {
        try (ZipInputStream zis = new ZipInputStream(new ByteArrayInputStream(bytes))) {
            ZipEntry entry;
            while ((entry = zis.getNextEntry()) != null) {
                if ("word/document.xml".equals(entry.getName())) {
                    return parseWordXml(zis);
                }
            }
            throw new BadRequestException("Malformed DOCX document: missing word/document.xml");
        } catch (BadRequestException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BadRequestException("Malformed or unreadable DOCX document");
        }
    }

    private String parseWordXml(InputStream xmlStream) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
        factory.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        factory.setNamespaceAware(true);

        Document doc = factory.newDocumentBuilder().parse(xmlStream);
        NodeList paragraphs = doc.getElementsByTagNameNS("*", "p");
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < paragraphs.getLength(); i++) {
            String line = paragraphs.item(i).getTextContent();
            if (line != null && !line.isBlank()) {
                sb.append(line.trim()).append('\n');
            }
        }
        return sb.toString();
    }

    private boolean isPdf(String contentType, String filename) {
        return "application/pdf".equalsIgnoreCase(contentType)
                || (filename != null && filename.toLowerCase().endsWith(".pdf"));
    }

    private boolean isDocx(String contentType, String filename) {
        return "application/vnd.openxmlformats-officedocument.wordprocessingml.document".equalsIgnoreCase(contentType)
                || (filename != null && filename.toLowerCase().endsWith(".docx"));
    }
}
