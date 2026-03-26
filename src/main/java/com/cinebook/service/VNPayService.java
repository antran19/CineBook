package com.cinebook.service;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Service;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.*;

/**
 * VNPay Payment Service - Tích hợp cổng thanh toán VNPay
 * 
 * VNPay là cổng thanh toán trực tuyến phổ biến tại Việt Nam.
 * Luồng thanh toán:
 *   1. Tạo URL thanh toán → Redirect user đến VNPay
 *   2. User nhập thông tin thẻ/ngân hàng trên VNPay
 *   3. VNPay gọi callback URL (vnp_ReturnUrl) kèm kết quả
 *   4. Server xác minh chữ ký HMAC-SHA512 → cập nhật đơn hàng
 * 
 * LƯU Ý: Đây là môi trường SANDBOX (test), không trừ tiền thật.
 * Khi deploy lên production, cần đổi sang thông tin thật từ VNPay.
 */
@Service
public class VNPayService {

    // === CẤU HÌNH VNPay SANDBOX (MÔI TRƯỜNG TEST) ===
    // Thông tin lấy từ email VNPay sau khi đăng ký tại: https://sandbox.vnpayment.vn/devreg/
    // DEMO_MODE = true  → Giả lập luôn thành công (không cần VNPay Sandbox)
    // DEMO_MODE = false → Kết nối VNPay Sandbox thật (redirect sang trang VNPay, nhập thẻ test)
    private static final boolean DEMO_MODE = false;  // ← ĐÃ TẮT DEMO, dùng VNPay thật
    
    // URL trang thanh toán VNPay Sandbox
    private static final String VNP_PAY_URL = "https://sandbox.vnpayment.vn/paymentv2/vpcpay.html";
    
    // Mã định danh website trên hệ thống VNPay (lấy từ email VNPay gửi)
    private static final String VNP_TMN_CODE = "XKLPHI7W";
    
    // Chuỗi bí mật dùng để ký HMAC-SHA512, đảm bảo dữ liệu không bị giả mạo
    private static final String VNP_HASH_SECRET = "J3C9MA77EY9NRVJNO1NC7KODW9Z02Q0D";
    
    // URL API truy vấn giao dịch / hoàn tiền
    private static final String VNP_API_URL = "https://sandbox.vnpayment.vn/merchant_webapi/api/transaction";
    private static final String VNP_VERSION = "2.1.0";                 // Phiên bản API
    private static final String VNP_COMMAND = "pay";                    // Lệnh thanh toán

    /**
     * Tạo URL thanh toán VNPay
     * 
     * @param orderId    Mã đơn hàng (bookingCode)
     * @param amount     Số tiền thanh toán (VND)
     * @param orderInfo  Mô tả đơn hàng
     * @param request    HttpServletRequest để lấy IP client
     * @return URL để redirect user đến trang thanh toán VNPay
     */
    public String createPaymentUrl(String orderId, long amount, String orderInfo,
                                    HttpServletRequest request) {
        // DEMO MODE: redirect thẳng về callback URL với kết quả thành công
        if (DEMO_MODE) {
            String returnUrl = getBaseUrl(request) + "/bookings/vnpay-return";
            return returnUrl + "?vnp_ResponseCode=00&vnp_TxnRef=" + orderId 
                    + "&vnp_Amount=" + (amount * 100) + "&vnp_OrderInfo=" 
                    + URLEncoder.encode(orderInfo, StandardCharsets.UTF_8)
                    + "&vnp_TransactionNo=DEMO" + System.currentTimeMillis()
                    + "&vnp_SecureHash=DEMO_MODE";
        }
        
        // Lấy IP của người dùng
        String ipAddress = getIpAddress(request);

        // Tạo map chứa tất cả params gửi đến VNPay
        Map<String, String> vnpParams = new TreeMap<>();
        vnpParams.put("vnp_Version", VNP_VERSION);
        vnpParams.put("vnp_Command", VNP_COMMAND);
        vnpParams.put("vnp_TmnCode", VNP_TMN_CODE);
        vnpParams.put("vnp_Amount", String.valueOf(amount * 100)); // VNPay yêu cầu nhân 100
        vnpParams.put("vnp_CurrCode", "VND");
        vnpParams.put("vnp_TxnRef", orderId);                     // Mã giao dịch unique
        vnpParams.put("vnp_OrderInfo", orderInfo);
        vnpParams.put("vnp_OrderType", "billpayment");
        vnpParams.put("vnp_Locale", "vn");                         // Ngôn ngữ: Tiếng Việt
        vnpParams.put("vnp_IpAddr", ipAddress);

        // URL callback khi thanh toán xong → server nhận kết quả
        String returnUrl = getBaseUrl(request) + "/bookings/vnpay-return";
        vnpParams.put("vnp_ReturnUrl", returnUrl);

        // Timestamp tạo giao dịch + thời gian hết hạn (15 phút)
        Calendar calendar = Calendar.getInstance(TimeZone.getTimeZone("Etc/GMT+7"));
        SimpleDateFormat formatter = new SimpleDateFormat("yyyyMMddHHmmss");
        String createDate = formatter.format(calendar.getTime());
        vnpParams.put("vnp_CreateDate", createDate);

        calendar.add(Calendar.MINUTE, 15);
        String expireDate = formatter.format(calendar.getTime());
        vnpParams.put("vnp_ExpireDate", expireDate);

        // Tạo chuỗi hash và URL
        StringBuilder hashData = new StringBuilder();
        StringBuilder query = new StringBuilder();

        Iterator<Map.Entry<String, String>> itr = vnpParams.entrySet().iterator();
        while (itr.hasNext()) {
            Map.Entry<String, String> entry = itr.next();
            String fieldName = entry.getKey();
            String fieldValue = entry.getValue();
            if (fieldValue != null && !fieldValue.isEmpty()) {
                // Build hash data (không encode)
                hashData.append(fieldName).append('=').append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                // Build query string (có encode)
                query.append(URLEncoder.encode(fieldName, StandardCharsets.US_ASCII))
                     .append('=')
                     .append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                if (itr.hasNext()) {
                    hashData.append('&');
                    query.append('&');
                }
            }
        }

        // Ký hash bằng HMAC-SHA512
        String secureHash = hmacSHA512(VNP_HASH_SECRET, hashData.toString());
        query.append("&vnp_SecureHash=").append(secureHash);

        return VNP_PAY_URL + "?" + query.toString();
    }

    /**
     * Xác minh kết quả thanh toán từ VNPay callback
     * 
     * Kiểm tra vnp_SecureHash có khớp không → đảm bảo dữ liệu không bị giả mạo
     * 
     * @param params Tất cả params VNPay gửi về qua callback URL
     * @return true nếu chữ ký hợp lệ
     */
    public boolean validatePaymentResponse(Map<String, String> params) {
        // DEMO MODE: luôn hợp lệ
        if (DEMO_MODE) return true;
        
        // Lấy secure hash từ response
        String vnpSecureHash = params.get("vnp_SecureHash");
        if (vnpSecureHash == null) return false;

        // Loại bỏ hash fields ra khỏi params để tính lại
        Map<String, String> fields = new TreeMap<>(params);
        fields.remove("vnp_SecureHash");
        fields.remove("vnp_SecureHashType");

        // Tạo lại hash data từ params (đã sort bằng TreeMap)
        StringBuilder hashData = new StringBuilder();
        Iterator<Map.Entry<String, String>> itr = fields.entrySet().iterator();
        while (itr.hasNext()) {
            Map.Entry<String, String> entry = itr.next();
            String fieldValue = entry.getValue();
            if (fieldValue != null && !fieldValue.isEmpty()) {
                hashData.append(entry.getKey()).append('=')
                        .append(URLEncoder.encode(fieldValue, StandardCharsets.US_ASCII));
                if (itr.hasNext()) hashData.append('&');
            }
        }

        // So sánh hash gốc vs hash tính lại
        String computedHash = hmacSHA512(VNP_HASH_SECRET, hashData.toString());
        return computedHash.equalsIgnoreCase(vnpSecureHash);
    }

    /**
     * Kiểm tra giao dịch có thành công không
     * 
     * VNPay trả về mã "00" = thành công
     */
    public boolean isPaymentSuccess(Map<String, String> params) {
        String responseCode = params.get("vnp_ResponseCode");
        return "00".equals(responseCode);
    }

    /**
     * Mã hóa HMAC-SHA512
     * 
     * Dùng để tạo chữ ký số cho request/response VNPay.
     * HMAC = Hash-based Message Authentication Code
     * → Đảm bảo dữ liệu không bị thay đổi giữa đường.
     */
    private String hmacSHA512(String key, String data) {
        try {
            Mac hmac512 = Mac.getInstance("HmacSHA512");
            SecretKeySpec secretKey = new SecretKeySpec(key.getBytes(StandardCharsets.UTF_8), "HmacSHA512");
            hmac512.init(secretKey);
            byte[] result = hmac512.doFinal(data.getBytes(StandardCharsets.UTF_8));

            // Convert byte array thành hex string
            StringBuilder sb = new StringBuilder();
            for (byte b : result) {
                sb.append(String.format("%02x", b & 0xff));
            }
            return sb.toString();
        } catch (Exception e) {
            throw new RuntimeException("Lỗi tạo HMAC-SHA512", e);
        }
    }

    /**
     * Lấy IP address của client
     * 
     * Kiểm tra header X-Forwarded-For (khi có reverse proxy/load balancer)
     * trước khi dùng getRemoteAddr()
     */
    private String getIpAddress(HttpServletRequest request) {
        String ip = request.getHeader("X-FORWARDED-FOR");
        if (ip == null || ip.isEmpty()) {
            ip = request.getRemoteAddr();
        }
        return ip;
    }

    /**
     * Lấy base URL của ứng dụng (để tạo callback URL)
     * VD: http://localhost:8080
     */
    private String getBaseUrl(HttpServletRequest request) {
        String scheme = request.getScheme();
        String serverName = request.getServerName();
        int serverPort = request.getServerPort();
        String contextPath = request.getContextPath();

        StringBuilder url = new StringBuilder();
        url.append(scheme).append("://").append(serverName);
        if ((scheme.equals("http") && serverPort != 80) ||
            (scheme.equals("https") && serverPort != 443)) {
            url.append(":").append(serverPort);
        }
        url.append(contextPath);
        return url.toString();
    }
}
