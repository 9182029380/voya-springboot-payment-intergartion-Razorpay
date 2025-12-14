package com.example.enrollment.service;

import com.razorpay.Order;
import com.razorpay.RazorpayClient;
import com.razorpay.RazorpayException;
import com.razorpay.Utils;
import lombok.extern.slf4j.Slf4j;
import org.json.JSONObject;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
public class RazorpayService {

    @Value("${razorpay.key.id}")
    private String keyId;

    @Value("${razorpay.key.secret}")
    private String keySecret;

    @Value("${course.amount}")
    private int courseAmount;

    @Value("${course.name}")
    private String courseName;

    private RazorpayClient razorpayClient;

    private RazorpayClient getClient() throws RazorpayException {
        if (razorpayClient == null) {
            razorpayClient = new RazorpayClient(keyId, keySecret);
        }
        return razorpayClient;
    }

    public Order createOrder(String studentEmail) throws RazorpayException {
        JSONObject orderRequest = new JSONObject();
        orderRequest.put("amount", courseAmount * 100); // Amount in paise
        orderRequest.put("currency", "INR");
        orderRequest.put("receipt", "receipt_" + System.currentTimeMillis());

        JSONObject notes = new JSONObject();
        notes.put("student_email", studentEmail);
        notes.put("course_name", courseName);
        orderRequest.put("notes", notes);

        Order order = getClient().orders.create(orderRequest);


        return order;
    }

    public boolean verifyPaymentSignature(String orderId, String paymentId, String signature) {
        try {
            JSONObject options = new JSONObject();
            options.put("razorpay_order_id", orderId);
            options.put("razorpay_payment_id", paymentId);
            options.put("razorpay_signature", signature);

            boolean isValid = Utils.verifyPaymentSignature(options, keySecret);
            log.info("Payment signature verification: {}", isValid);

            return isValid;
        } catch (RazorpayException e) {
            log.error("Error verifying payment signature", e);
            return false;
        }
    }

    public String getKeyId() {
        return keyId;
    }

    public int getCourseAmount() {
        return courseAmount;
    }
}
