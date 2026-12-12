package ua.expensetracker.report;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Objects;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.PDType0Font;
import org.apache.pdfbox.pdmodel.font.PDFont;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;

/** Формує багатосторінковий PDF-документ зі списку текстових рядків. */
public final class PdfReportGenerator {
    /** Генерує PDF і повертає його байти, розбиваючи текст на сторінки. */
    public byte[] generate(List<String> lines) throws IOException {
        Objects.requireNonNull(lines, "lines");
        try (PDDocument document = new PDDocument(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            String fontPath = System.getenv("EXPENSE_PDF_FONT");
            PDFont font = fontPath == null || fontPath.isBlank()
                    ? new PDType1Font(Standard14Fonts.FontName.HELVETICA)
                    : PDType0Font.load(document, new File(fontPath));
            PDPageContentStream content = null;
            int row = 0;
            for (String sourceLine : lines) {
                if (row % 45 == 0) {
                    if (content != null) { content.endText(); content.close(); }
                    PDPage page = new PDPage(PDRectangle.A4);
                    document.addPage(page);
                    content = new PDPageContentStream(document, page);
                    content.beginText();
                    content.setFont(font, 12);
                    content.setLeading(16);
                    content.newLineAtOffset(50, 780);
                }
                String line = Objects.requireNonNull(sourceLine).replaceAll("\\r\\n|\\r|\\n", " ");
                content.showText(fontPath == null || fontPath.isBlank() ? toPdfText(line) : line);
                content.newLine();
                row++;
            }
            if (content != null) { content.endText(); content.close(); }
            document.save(output);
            return output.toByteArray();
        }
    }

    /** Замінює символи поза ASCII на сумісні з базовим шрифтом PDF знаки питання. */
    private String toPdfText(String line) {
        return Objects.requireNonNull(line).replaceAll("[^\\x20-\\x7E]", "?");
    }
}
