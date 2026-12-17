package com.sigl.appreciations.infrastructure;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import com.sigl.appreciations.application.SummaryDocumentWriter;
import java.io.ByteArrayOutputStream;
import org.springframework.stereotype.Component;

@Component
class OpenPdfSummaryWriter implements SummaryDocumentWriter {

  @Override
  public byte[] write(Sheet sheet) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Document document = new Document();
    try {
      PdfWriter.getInstance(document, out);
      document.open();
      document.add(new Paragraph("Appraisal summary"));
      document.add(new Paragraph("Period: " + sheet.period()));
      document.add(new Paragraph("Apprentice: " + sheet.apprenticeId()));
      PdfPTable table = new PdfPTable(3);
      table.setSpacingBefore(12);
      table.addCell("Criterion");
      table.addCell("Level");
      table.addCell("Period");
      sheet
          .lines()
          .forEach(
              line -> {
                table.addCell(line.criterion());
                table.addCell(line.score() + " / " + line.maxScore());
                table.addCell(line.period());
              });
      document.add(table);
    } catch (DocumentException e) {
      throw new IllegalStateException("The summary sheet could not be rendered", e);
    } finally {
      document.close();
    }
    return out.toByteArray();
  }
}
