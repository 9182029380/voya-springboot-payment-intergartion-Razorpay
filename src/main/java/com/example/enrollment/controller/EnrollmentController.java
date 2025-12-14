package com.example.enrollment.controller;

import com.example.enrollment.entity.Student;
import com.example.enrollment.service.RazorpayService;
import com.example.enrollment.service.StudentService;
import com.razorpay.Order;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.time.LocalDateTime;
import java.util.Map;

@Controller
@RequiredArgsConstructor
@Slf4j
public class EnrollmentController {

    private final StudentService studentService;
    private final RazorpayService razorpayService;

    @Value("${course.name}")
    private String courseName;

    @Value("${course.amount}")
    private int courseAmount;

    @Value("${course.duration}")
    private String courseDuration;

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("student", new Student());
        model.addAttribute("courseName", courseName);
        model.addAttribute("courseAmount", courseAmount);
        model.addAttribute("courseDuration", courseDuration);
        return "index";
    }

    @PostMapping("/register")
    public String registerStudent(@Valid @ModelAttribute("student") Student student,
                                  BindingResult result,
                                  RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            return "index";
        }

        try {
            Student registeredStudent = studentService.registerStudent(student);
            redirectAttributes.addFlashAttribute("email", registeredStudent.getEmail());
            redirectAttributes.addFlashAttribute("message", "OTP sent to your email!");
            return "redirect:/verify-otp";
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
            return "redirect:/";
        }
    }

    @GetMapping("/verify-otp")
    public String showOtpPage(Model model) {
        return "verify-otp";
    }

    @PostMapping("/verify-otp")
    @ResponseBody
    public Map<String, Object> verifyOTP(@RequestParam String email, @RequestParam String otp) {
        boolean verified = studentService.verifyOTP(email, otp);

        if (verified) {
            return Map.of("success", true, "message", "Email verified successfully!");
        } else {
            return Map.of("success", false, "message", "Invalid or expired OTP");
        }
    }

    @PostMapping("/resend-otp")
    @ResponseBody
    public Map<String, Object> resendOTP(@RequestParam String email) {
        try {
            studentService.resendOTP(email);
            return Map.of("success", true, "message", "OTP resent successfully!");
        } catch (Exception e) {
            return Map.of("success", false, "message", e.getMessage());
        }
    }

    @GetMapping("/payment")
    public String showPaymentPage(@RequestParam String email, Model model, RedirectAttributes redirectAttributes) {
        Student student = studentService.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        if (!student.isEmailVerified()) {
            redirectAttributes.addFlashAttribute("error", "Please verify your email first");
            return "redirect:/verify-otp";
        }

        try {
            Order order = razorpayService.createOrder(email);
            student.setRazorpayOrderId(order.get("id"));
            studentService.updatePaymentDetails(student);

            model.addAttribute("student", student);
            model.addAttribute("orderId", order.get("id"));
            model.addAttribute("amount", courseAmount);
            model.addAttribute("keyId", razorpayService.getKeyId());
            model.addAttribute("courseName", courseName);

            return "payment";
        } catch (Exception e) {
            log.error("Error creating order", e);
            redirectAttributes.addFlashAttribute("error", "Error creating payment order");
            return "redirect:/";
        }
    }

    @PostMapping("/payment/verify")
    @ResponseBody
    public Map<String, Object> verifyPayment(@RequestBody Map<String, String> paymentData) {
        try {
            String orderId = paymentData.get("razorpay_order_id");
            String paymentId = paymentData.get("razorpay_payment_id");
            String signature = paymentData.get("razorpay_signature");

            boolean verified = razorpayService.verifyPaymentSignature(orderId, paymentId, signature);

            if (verified) {
                Student student = studentService.findByOrderId(orderId)
                        .orElseThrow(() -> new RuntimeException("Student not found"));

                student.setPaymentStatus(Student.PaymentStatus.COMPLETED);
                student.setRazorpayPaymentId(paymentId);
                student.setEnrollmentDate(LocalDateTime.now());
                studentService.updatePaymentDetails(student);

                // Send enrollment confirmation email
                studentService.sendEnrollmentEmail(student);

                return Map.of("success", true, "message", "Payment successful!");
            } else {
                return Map.of("success", false, "message", "Payment verification failed");
            }
        } catch (Exception e) {
            log.error("Error verifying payment", e);
            return Map.of("success", false, "message", "Error processing payment");
        }
    }

    @GetMapping("/success")
    public String successPage(Model model) {
        model.addAttribute("courseName", courseName);
        return "success";
    }
}
