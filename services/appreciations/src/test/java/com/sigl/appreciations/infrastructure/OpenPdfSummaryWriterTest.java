package com.sigl.appreciations.infrastructure;

import static org.assertj.core.api.Assertions.assertThat;

import com.lowagie.text.pdf.PdfReader;
import com.lowagie.text.pdf.parser.PdfTextExtractor;
import com.sigl.appreciations.application.SummaryDocumentWriter.Line;
import com.sigl.appreciations.application.SummaryDocumentWriter.Sheet;
import java.io.IOException;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class OpenPdfSummaryWriterTest {

  @Test
  void writesAPdfWithCriteriaLevelsAndPeriods() throws IOException {
    Sheet sheet =
        new Sheet(
            UUID.randomUUID(), "2030-S1", List.of(new Line("Teamwork", 4, 5, "2030-S1")));

    byte[] pdf = new OpenPdfSummaryWriter().write(sheet);

    assertThat(new String(pdf, 0, 5)).isEqualTo("%PDF-");
    PdfReader reader = new PdfReader(pdf);
    String text = new PdfTextExtractor(reader).getTextFromPage(1);
    assertThat(text).contains("Teamwork").contains("4 / 5").contains("2030-S1");
  }
}
