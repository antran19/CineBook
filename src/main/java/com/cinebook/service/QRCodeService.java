package com.cinebook.service;

import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Map;

/**
 * QRCodeService — Tạo mã QR cho vé điện tử
 * Sử dụng ZXing library (đã có trong pom.xml)
 */
@Service
@Slf4j
public class QRCodeService {

    /**
     * Tạo QR code dạng Base64 PNG cho booking
     * @param bookingCode mã vé (VD: CB1774294363474)
     * @return base64 encoded PNG image
     */
    public String generateQRCodeBase64(String bookingCode) {
        try {
            // Nội dung QR: URL check-in hoặc mã vé
            String qrContent = "CINEBOOK:" + bookingCode;

            QRCodeWriter qrWriter = new QRCodeWriter();
            Map<EncodeHintType, Object> hints = Map.of(
                    EncodeHintType.CHARACTER_SET, "UTF-8",
                    EncodeHintType.MARGIN, 1
            );

            BitMatrix matrix = qrWriter.encode(qrContent, BarcodeFormat.QR_CODE, 300, 300, hints);

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            MatrixToImageWriter.writeToStream(matrix, "PNG", outputStream);

            String base64 = Base64.getEncoder().encodeToString(outputStream.toByteArray());
            log.info("📱 QR Code tạo thành công: {}", bookingCode);
            return "data:image/png;base64," + base64;

        } catch (WriterException | IOException e) {
            log.warn("⚠️ Không thể tạo QR Code: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Validate mã QR khi nhân viên quét
     * @param qrContent nội dung quét được
     * @return bookingCode nếu hợp lệ, null nếu không
     */
    public String parseQRCode(String qrContent) {
        if (qrContent != null && qrContent.startsWith("CINEBOOK:")) {
            return qrContent.substring("CINEBOOK:".length());
        }
        return null;
    }
}
