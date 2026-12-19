package com.sigl.projets.application;

import com.sigl.projets.application.AssignmentDashboardService.AlertReason;
import com.sigl.projets.application.PortfolioService.LateMilestone;
import com.sigl.projets.application.PortfolioService.Portfolio;
import com.sigl.projets.application.PortfolioService.PortfolioAlert;
import com.sigl.projets.domain.ProjectStatus;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.openpdf.text.Document;
import org.openpdf.text.Element;
import org.openpdf.text.Font;
import org.openpdf.text.FontFactory;
import org.openpdf.text.PageSize;
import org.openpdf.text.Paragraph;
import org.openpdf.text.Phrase;
import org.openpdf.text.pdf.PdfPCell;
import org.openpdf.text.pdf.PdfPTable;
import org.openpdf.text.pdf.PdfWriter;
import org.springframework.stereotype.Component;

/**
 * Story L06: the portfolio indicators of L04 as a CSV or PDF file, with the same figures as the
 * dashboard. Labels are in French: the files are read by the management committee.
 */
@Component
public class PortfolioExport {

  static final Map<ProjectStatus, String> STATUS_LABELS =
      Map.of(
          ProjectStatus.DRAFT, "Brouillon",
          ProjectStatus.IN_PROGRESS, "En cours",
          ProjectStatus.SUSPENDED, "Suspendu",
          ProjectStatus.CLOSED, "Clôturé",
          ProjectStatus.ARCHIVED, "Archivé");

  static final Map<AlertReason, String> ALERT_LABELS =
      Map.of(
          AlertReason.FULL_LOAD, "Charge complète",
          AlertReason.SCHEDULE_CONFLICT, "Conflit de calendrier");

  private static final DateTimeFormatter FRENCH_DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

  /** Excel opens a semicolon-separated file with a byte order mark correctly in French. */
  private static final char SEPARATOR = ';';

  private static final String BOM = "\uFEFF";

  public byte[] csv(Portfolio portfolio) {
    List<List<String>> rows = new ArrayList<>();
    rows.add(List.of("Projets par état"));
    rows.add(List.of("État", "Nombre de projets"));
    statusRows(portfolio).forEach(rows::add);
    rows.add(List.of());
    rows.add(List.of("Jalons en retard"));
    rows.add(List.of("Projet", "Jalon", "Échéance"));
    lateRows(portfolio).forEach(rows::add);
    rows.add(List.of());
    rows.add(List.of("Alertes du " + date(portfolio.alertsFrom()) + " au " + date(portfolio.alertsTo())));
    rows.add(List.of("Apprenti", "Alerte", "Projet", "Date", "Événement du calendrier"));
    alertRows(portfolio).forEach(rows::add);
    String text =
        rows.stream()
            .map(row -> row.stream().map(PortfolioExport::csvField).collect(Collectors.joining(String.valueOf(SEPARATOR))))
            .collect(Collectors.joining("\r\n", BOM, "\r\n"));
    return text.getBytes(StandardCharsets.UTF_8);
  }

  public byte[] pdf(Portfolio portfolio, LocalDate today) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    Document document = new Document(PageSize.A4.rotate());
    PdfWriter.getInstance(document, out);
    document.open();
    Font title = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
    Font heading = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
    document.add(new Paragraph("Indicateurs du portefeuille de projets au " + date(today), title));

    document.add(section("Projets par état", heading));
    document.add(table(List.of("État", "Nombre de projets"), statusRows(portfolio)));

    document.add(section("Jalons en retard", heading));
    document.add(table(List.of("Projet", "Jalon", "Échéance"), lateRows(portfolio)));

    document.add(
        section("Alertes du " + date(portfolio.alertsFrom()) + " au " + date(portfolio.alertsTo()), heading));
    document.add(table(List.of("Apprenti", "Alerte", "Projet", "Date", "Événement du calendrier"), alertRows(portfolio)));
    document.close();
    return out.toByteArray();
  }

  private static Stream<List<String>> statusRows(Portfolio portfolio) {
    return Stream.of(ProjectStatus.values())
        .map(s -> List.of(STATUS_LABELS.get(s), String.valueOf(portfolio.projectsByStatus().getOrDefault(s, 0L))));
  }

  private static Stream<List<String>> lateRows(Portfolio portfolio) {
    return portfolio.lateMilestones().stream()
        .map((LateMilestone m) -> List.of(m.projectName(), m.label(), date(m.dueDate())));
  }

  private static Stream<List<String>> alertRows(Portfolio portfolio) {
    return portfolio.alerts().stream()
        .map(
            (PortfolioAlert a) ->
                List.of(
                    a.apprenticeId().toString(),
                    ALERT_LABELS.get(a.reason()),
                    nullToEmpty(a.projectName()),
                    date(a.date()),
                    nullToEmpty(a.calendarEventType())));
  }

  private static Paragraph section(String text, Font font) {
    Paragraph paragraph = new Paragraph(text, font);
    paragraph.setSpacingBefore(14);
    paragraph.setSpacingAfter(6);
    return paragraph;
  }

  private static PdfPTable table(List<String> headers, Stream<List<String>> rows) {
    PdfPTable table = new PdfPTable(headers.size());
    table.setWidthPercentage(100);
    table.setHorizontalAlignment(Element.ALIGN_LEFT);
    Font bold = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
    Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);
    headers.forEach(h -> table.addCell(new PdfPCell(new Phrase(h, bold))));
    table.setHeaderRows(1);
    rows.forEach(row -> row.forEach(cell -> table.addCell(new PdfPCell(new Phrase(cell, normal)))));
    return table;
  }

  private static String date(LocalDate date) {
    return date == null ? "" : date.format(FRENCH_DATE);
  }

  private static String nullToEmpty(String text) {
    return text == null ? "" : text;
  }

  /** Quotes a field holding the separator, a quote or a line break, and neutralizes formulas. */
  static String csvField(String value) {
    String text = value;
    // A cell starting with = + - or @ would run as a formula in a spreadsheet (CSV injection).
    if (!text.isEmpty() && "=+-@".indexOf(text.charAt(0)) >= 0) {
      text = "'" + text;
    }
    if (text.indexOf(SEPARATOR) >= 0 || text.indexOf('"') >= 0 || text.indexOf('\n') >= 0 || text.indexOf('\r') >= 0) {
      return '"' + text.replace("\"", "\"\"") + '"';
    }
    return text;
  }
}
