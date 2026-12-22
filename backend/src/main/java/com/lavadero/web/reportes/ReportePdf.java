package com.lavadero.web.reportes;

import com.lavadero.web.common.Moneda;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Arma el PDF de un {@link ResumenReporte} (diario, semanal o a pedido). */
public final class ReportePdf {

    private static final DateTimeFormatter GENERADO = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    private ReportePdf() {
    }

    public static byte[] generar(String titulo, String lavadero, ResumenReporte resumen) {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        Document documento = new Document(PageSize.A4, 48, 48, 48, 48);
        PdfWriter.getInstance(documento, salida);
        documento.open();

        Font fuenteTitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
        Font fuenteSubtitulo = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 12);
        Font fuenteNormal = FontFactory.getFont(FontFactory.HELVETICA, 11);
        Font fuenteChica = FontFactory.getFont(FontFactory.HELVETICA, 8);

        documento.add(new Paragraph(titulo, fuenteTitulo));
        if (lavadero != null && !lavadero.isBlank()) {
            documento.add(new Paragraph(lavadero, fuenteSubtitulo));
        }
        documento.add(new Paragraph("Período: " + resumen.periodo(), fuenteNormal));
        documento.add(new Paragraph(" "));

        PdfPTable general = tabla(2);
        fila(general, "Vehículos ingresados", String.valueOf(resumen.vehiculosIngresados()), fuenteNormal);
        fila(general, "Cantidad de servicios realizados", String.valueOf(resumen.serviciosRealizados()), fuenteNormal);
        documento.add(general);

        documento.add(new Paragraph("Servicios por tipo", fuenteSubtitulo));
        PdfPTable servicios = tabla(3);
        encabezado(servicios, fuenteSubtitulo, "Servicio", "Cantidad", "Monto");
        for (ReporteServicio servicio : resumen.porServicio()) {
            servicios.addCell(celda(servicio.servicio(), fuenteNormal, Element.ALIGN_LEFT));
            servicios.addCell(celda(String.valueOf(servicio.cantidad()), fuenteNormal, Element.ALIGN_RIGHT));
            servicios.addCell(celda(Moneda.formatear(servicio.total()), fuenteNormal, Element.ALIGN_RIGHT));
        }
        documento.add(servicios);

        documento.add(new Paragraph("Recaudación", fuenteSubtitulo));
        PdfPTable caja = tabla(2);
        fila(caja, "Efectivo", Moneda.formatear(resumen.totalEfectivo()), fuenteNormal);
        fila(caja, "Transferencia", Moneda.formatear(resumen.totalTransferencia()), fuenteNormal);
        fila(caja, "Monto total recaudado", Moneda.formatear(resumen.total()), fuenteSubtitulo);
        fila(caja, "Órdenes cobradas", String.valueOf(resumen.ordenesCobradas()), fuenteNormal);
        documento.add(caja);

        documento.add(new Paragraph("Generado el " + GENERADO.format(LocalDateTime.now()), fuenteChica));
        documento.close();
        return salida.toByteArray();
    }

    private static PdfPTable tabla(int columnas) {
        PdfPTable tabla = new PdfPTable(columnas);
        tabla.setWidthPercentage(100);
        tabla.setSpacingBefore(6);
        tabla.setSpacingAfter(14);
        return tabla;
    }

    private static void encabezado(PdfPTable tabla, Font fuente, String... titulos) {
        for (String titulo : titulos) {
            tabla.addCell(celda(titulo, fuente, Element.ALIGN_LEFT));
        }
    }

    private static void fila(PdfPTable tabla, String etiqueta, String valor, Font fuente) {
        tabla.addCell(celda(etiqueta, fuente, Element.ALIGN_LEFT));
        tabla.addCell(celda(valor, fuente, Element.ALIGN_RIGHT));
    }

    private static PdfPCell celda(String texto, Font fuente, int alineacion) {
        PdfPCell celda = new PdfPCell(new Phrase(texto, fuente));
        celda.setHorizontalAlignment(alineacion);
        celda.setPadding(5);
        return celda;
    }
}
