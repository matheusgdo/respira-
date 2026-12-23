package br.respira.lembrete;

import java.io.*;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.time.*;
import java.util.*;

/** Relatório A4 com fontes PDF padrão. Os bytes são enviados página a página. */
final class Report {
  private static final Charset LATIN = Charset.forName("windows-1252");
  private final OutputStream out;
  private final ArrayList<Integer> offsets = new ArrayList<>();
  private int written;

  Report(OutputStream out) {
    this.out = out;
  }

  private void put(String s) throws IOException {
    byte[] buf = s.getBytes(StandardCharsets.US_ASCII);
    out.write(buf);
    written += buf.length;
  }

  private void object(String body) throws IOException {
    offsets.add(written);
    put(offsets.size() + " 0 obj\n" + body + "\nendobj\n");
  }

  private String text(int x, int y, int size, boolean bold, String label) {
    StringBuilder hex = new StringBuilder();
    String digits = "0123456789ABCDEF";
    for (byte b : label.getBytes(LATIN))
      hex.append(digits.charAt((b & 255) >> 4)).append(digits.charAt(b & 15));
    return "BT /"
        + (bold ? "B" : "R")
        + " "
        + size
        + " Tf "
        + x
        + " "
        + y
        + " Td <"
        + hex
        + "> Tj ET\n";
  }

  void write(History h) throws IOException {
    int pages = Math.max(1, (h.records.size() + 23) / 24);
    put("%PDF-1.4\n");
    object("<< /Type /Catalog /Pages 2 0 R >>");
    StringBuilder refs = new StringBuilder();
    for (int i = 0; i < pages; i++) refs.append(5 + 2 * i).append(" 0 R ");
    object("<< /Type /Pages /Count " + pages + " /Kids [" + refs + "] >>");
    for (String f : new String[] {"Helvetica", "Helvetica-Bold"})
      object("<< /Type /Font /Subtype /Type1 /BaseFont /" + f + " /Encoding /WinAnsiEncoding >>");
    Iterator<Inhaler.Entry> it = h.records.iterator();
    for (int page = 1; page <= pages; page++) {
      object(
          "<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /R 3 0 R /B"
              + " 4 0 R >> >> /Contents "
              + (4 + 2 * page)
              + " 0 R >>");
      StringBuilder stream =
          new StringBuilder("0.06 0.24 0.25 rg 0 730 595 112 re f\n0.69 0.95 0.84 rg\n");
      stream.append(
          text(38, 801, 12, true, "RESPIRA     /     " + History.FULL.format(LocalDate.now())));
      stream.append("1 1 1 rg\n").append(text(38, 758, 25, true, "Histórico de uso registrado"));
      stream.append("0.08 0.36 0.32 rg\n");
      stream
          .append(text(40, 695, 11, true, "Data"))
          .append(text(118, 695, 11, true, "Horário"))
          .append(text(188, 695, 11, true, "Medicamento"))
          .append(text(423, 695, 11, true, "Uso"))
          .append(text(515, 695, 11, true, "Jatos"));
      if (h.records.isEmpty()) stream.append(text(40, 656, 13, false, "Nenhum registro."));
      for (int i = 0; i < 24 && it.hasNext(); i++) {
        Inhaler.Entry row = it.next();
        int y = 664 - 25 * i;
        if (i % 2 == 0)
          stream.append("0.94 0.97 0.96 rg 34 ").append(y - 7).append(" 527 25 re f\n");
        stream.append("0.08 0.18 0.19 rg\n");
        stream.append(text(40, y, 11, false, History.FULL.format(row.when)));
        stream.append(text(118, y, 11, true, Plan.CLOCK.format(row.when)));
        String name = row.name;
        stream.append(text(188, y, Math.min(11, 230 / Math.max(1, name.length())), false, name));
        stream
            .append(text(423, y, 11, false, row.type()))
            .append(text(515, y, 11, true, row.count > 0 ? row.quantity() : "–"));
      }
      stream
          .append("0.27 0.38 0.39 rg\n")
          .append(
              text(
                  38,
                  44,
                  10,
                  false,
                  "Horários dos registros. O traço indica quantidade não informada."));
      stream.append(text(465, 44, 10, true, "Página " + page + " de " + pages));
      object("<< /Length " + stream.length() + " >>\nstream\n" + stream + "endstream");
    }
    int position = written;
    put("xref\n0 " + (offsets.size() + 1) + "\n0000000000 65535 f \n");
    for (int offset : offsets) put(String.format(Locale.ROOT, "%010d 00000 n \n", offset));
    put(
        "trailer\n<< /Size "
            + (offsets.size() + 1)
            + " /Root 1 0 R >>\nstartxref\n"
            + position
            + "\n%%EOF\n");
  }
}
