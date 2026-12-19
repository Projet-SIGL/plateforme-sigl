package com.sigl.projets.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.sigl.projets.application.AssignmentDashboardService.AlertReason;
import com.sigl.projets.application.PortfolioService.LateMilestone;
import com.sigl.projets.application.PortfolioService.Portfolio;
import com.sigl.projets.application.PortfolioService.PortfolioAlert;
import com.sigl.projets.domain.ProjectStatus;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.openpdf.text.pdf.PdfReader;
import org.openpdf.text.pdf.parser.PdfTextExtractor;

class PortfolioExportTest {

  private final PortfolioExport export = new PortfolioExport();
  private final UUID apprentice = UUID.fromString("5a1e0000-0000-4000-8000-000000000001");

  private Portfolio portfolio() {
    Map<ProjectStatus, Long> counts = new EnumMap<>(ProjectStatus.class);
    for (ProjectStatus status : ProjectStatus.values()) {
      counts.put(status, 0L);
    }
    counts.put(ProjectStatus.IN_PROGRESS, 4L);
    counts.put(ProjectStatus.DRAFT, 1L);
    return new Portfolio(
        counts,
        List.of(new LateMilestone(UUID.randomUUID(), UUID.randomUUID(), "Intranet; v2", "Maquettes", LocalDate.of(2027, 2, 1))),
        List.of(new PortfolioAlert(apprentice, AlertReason.FULL_LOAD, null, null, null, null)),
        LocalDate.of(2027, 2, 15),
        LocalDate.of(2027, 5, 16));
  }

  @Test
  void theCsvHoldsTheSameFiguresAsTheDashboard() {
    String csv = new String(export.csv(portfolio()), StandardCharsets.UTF_8);

    assertThat(csv).startsWith("\uFEFFProjets par état\r\n");
    assertThat(csv).contains("En cours;4\r\n", "Brouillon;1\r\n", "Clôturé;0\r\n");
    assertThat(csv).contains("\"Intranet; v2\";Maquettes;01/02/2027\r\n");
    assertThat(csv).contains("Alertes du 15/02/2027 au 16/05/2027\r\n");
    assertThat(csv).contains(apprentice + ";Charge complète;;;\r\n");
  }

  @Test
  void aCsvFieldIsQuotedOrDefusedWhenNeeded() {
    assertThat(PortfolioExport.csvField("plain")).isEqualTo("plain");
    assertThat(PortfolioExport.csvField("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
    assertThat(PortfolioExport.csvField("two\nlines")).isEqualTo("\"two\nlines\"");
    assertThat(PortfolioExport.csvField("=HYPERLINK(\"x\")")).isEqualTo("\"'=HYPERLINK(\"\"x\"\")\"");
    assertThat(PortfolioExport.csvField("-1")).isEqualTo("'-1");
  }

  @Test
  void thePdfHoldsTheSameFiguresAsTheDashboard() throws Exception {
    byte[] pdf = export.pdf(portfolio(), LocalDate.of(2027, 2, 15));

    assertThat(new String(pdf, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");
    PdfReader reader = new PdfReader(pdf);
    String text = new PdfTextExtractor(reader).getTextFromPage(1);
    reader.close();
    assertThat(text)
        .contains("Indicateurs du portefeuille de projets au 15/02/2027")
        .contains("En cours", "4")
        .contains("Intranet; v2", "Maquettes", "01/02/2027")
        .contains("Charge complète");
  }
}
