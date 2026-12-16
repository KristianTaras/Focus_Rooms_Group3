package hr.algebra.export;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.common.PDRectangle;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.List;

// Izvoz u PDF Kostur (zaglavlje, poruke, podnozje)

@Component
public class PdfNoteExporter extends NoteExporter {

    private static final float MARGIN = 50;
    private static final float LINE_HEIGHT = 14;
    private static final int LINES_PER_PAGE = 48;

    @Override
    protected String contentType() {
        return "application/pdf";
    }

    @Override
    protected String extension() {
        return "pdf";
    }

    @Override
    protected byte[] render(List<String> lines) {
        try (PDDocument document = new PDDocument();
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {

            for (int start = 0; start < lines.size(); start += LINES_PER_PAGE) {
                int end = Math.min(start + LINES_PER_PAGE, lines.size());
                writePage(document, lines.subList(start, end));
            }
            document.save(out);
            return out.toByteArray();

        } catch (IOException e) {
            throw new IllegalStateException("PDF se ne može napraviti", e);
        }
    }

    private void writePage(PDDocument document, List<String> lines) throws IOException {
        PDPage page = new PDPage(PDRectangle.A4);
        document.addPage(page);

        try (PDPageContentStream content = new PDPageContentStream(document, page)) {
            content.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
            content.beginText();
            content.setLeading(LINE_HEIGHT);
            content.newLineAtOffset(MARGIN, page.getMediaBox().getHeight() - MARGIN);
            for (String line : lines) {
                content.showText(toPdfText(line));
                content.newLine();
            }
            content.endText();
        }
    }

    
    private String toPdfText(String line) {
        return line.replace('č', 'c').replace('Č', 'C')
                .replace('ć', 'c').replace('Ć', 'C')
                .replace('ž', 'z').replace('Ž', 'Z')
                .replace('š', 's').replace('Š', 'S')
                .replace('đ', 'd').replace('Đ', 'D')
                .replaceAll("[^\\x20-\\x7E]", "?");
    }
}