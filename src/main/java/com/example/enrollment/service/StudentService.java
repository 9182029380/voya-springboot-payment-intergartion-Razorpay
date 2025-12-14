package com.example.enrollment.service;


import com.example.enrollment.entity.Student;
import com.example.enrollment.repository.StudentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Random;

@Service
@RequiredArgsConstructor
@Transactional
public class StudentService {

    private final StudentRepository studentRepository;
    private final EmailService emailService;

    public Student registerStudent(Student student) {
        // Check if email already exists
        if (studentRepository.existsByEmail(student.getEmail())) {
            throw new RuntimeException("Email already registered");
        }

        // Generate OTP
        String otp = generateOTP();
        student.setOtpCode(otp);
        student.setOtpExpiry(LocalDateTime.now().plusMinutes(10));
        student.setEmailVerified(false);
        student.setPaymentStatus(Student.PaymentStatus.PENDING);
        student.setCreatedAt(LocalDateTime.now());

        // Save student
        Student savedStudent = studentRepository.save(student);

        // Send OTP email
        emailService.sendOtpEmail(student.getEmail(), otp);

        return savedStudent;
    }

    public boolean verifyOTP(String email, String otp) {
        Optional<Student> studentOpt = studentRepository.findByEmail(email);

        if (studentOpt.isEmpty()) {
            return false;
        }

        Student student = studentOpt.get();

        // Check if OTP matches and is not expired
        if (student.getOtpCode() != null &&
                student.getOtpCode().equals(otp) &&
                student.getOtpExpiry().isAfter(LocalDateTime.now())) {

            student.setEmailVerified(true);
            student.setOtpCode(null);
            student.setOtpExpiry(null);
            studentRepository.save(student);
            return true;
        }

        return false;
    }

    public void resendOTP(String email) {
        Student student = studentRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("Student not found"));

        String otp = generateOTP();
        student.setOtpCode(otp);
        student.setOtpExpiry(LocalDateTime.now().plusMinutes(10));
        studentRepository.save(student);

        emailService.sendOtpEmail(email, otp);
    }

    public Optional<Student> findByEmail(String email) {
        return studentRepository.findByEmail(email);
    }

    public Optional<Student> findByOrderId(String orderId) {
        return studentRepository.findByRazorpayOrderId(orderId);
    }

    public Student updatePaymentDetails(Student student) {
        return studentRepository.save(student);
    }

    public void sendEnrollmentEmail(Student student) {
        emailService.sendEnrollmentConfirmation(student);
    }

    private String generateOTP() {
        Random random = new Random();
        int otp = 100000 + random.nextInt(900000);
        return String.valueOf(otp);
    }
}