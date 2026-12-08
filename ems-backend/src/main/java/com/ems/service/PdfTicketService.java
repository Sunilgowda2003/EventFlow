package com.ems.service;

import com.ems.entity.Booking;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.lowagie.text.*;
import com.lowagie.text.pdf.PdfWriter;
import org.springframework.stereotype.Service;

import java.awt.Color;
import java.io.ByteArrayOutputStream;

@Service
public class PdfTicketService {

    public byte[] generateTicketPdf(Booking booking) {
        try (ByteArrayOutputStream pdfOut = new ByteArrayOutputStream()) {
            Document doc = new Document(PageSize.A5.rotate(), 32, 32, 28, 28);
            PdfWriter.getInstance(doc, pdfOut);
            doc.open();

            Font brandFont = new Font(Font.HELVETICA, 18, Font.BOLD, new Color(79, 70, 229));
            Font titleFont = new Font(Font.HELVETICA, 15, Font.BOLD, Color.DARK_GRAY);
            Font labelFont = new Font(Font.HELVETICA, 10, Font.NORMAL, Color.GRAY);
            Font valueFont = new Font(Font.HELVETICA, 11, Font.BOLD, Color.BLACK);

            doc.add(new Paragraph("EVENTFLOW DIGITAL BOARDING PASS", brandFont));
            doc.add(new Paragraph("Reference: " + booking.getBookingReference(), valueFont));
            doc.add(Chunk.NEWLINE);

            doc.add(new Paragraph(booking.getEvent().getTitle(), titleFont));
            doc.add(new Paragraph("Venue: " + booking.getEvent().getVenue().getName() + ", " + booking.getEvent().getVenue().getCity(), labelFont));
            doc.add(new Paragraph("Starts: " + booking.getEvent().getStartTime().toString(), labelFont));
            doc.add(Chunk.NEWLINE);

            String tier = booking.getTierName() != null ? booking.getTierName() : "Standard Pass";
            doc.add(new Paragraph("Attendee: " + booking.getUser().getName() + "  |  Tier: " + tier, valueFont));
            doc.add(new Paragraph("Passes: " + booking.getSeatCount() + "  |  Paid: INR " + booking.getTotalAmount(), valueFont));
            if (booking.getPaymentId() != null) {
                doc.add(new Paragraph("Payment ID: " + booking.getPaymentId(), labelFont));
            }

            // Generate high-contrast ZXing QR Code
            QRCodeWriter qrWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrWriter.encode(booking.getBookingReference(), BarcodeFormat.QR_CODE, 130, 130);
            ByteArrayOutputStream qrOut = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(bitMatrix, "PNG", qrOut);

            Image qrImage = Image.getInstance(qrOut.toByteArray());
            qrImage.setAbsolutePosition(420, 45);
            doc.add(qrImage);

            doc.close();
            return pdfOut.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Failed to generate PDF ticket", e);
        }
    }
}