package com.example.enrollment.service;


import com.example.enrollment.entity.Student;
import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${spring.mail.username}")
    private String fromEmail;

    @Value("${course.name}")
    private String courseName;

    @Value("${course.meet.link}")
    private String meetLink;

    @Value("${course.duration}")
    private String courseDuration;

    public void sendOtpEmail(String toEmail, String otp) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(toEmail);
            helper.setSubject("Email Verification - OTP Code");

            String htmlContent = buildOtpEmailContent(otp);
            helper.setText(htmlContent, true);

            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send OTP email", e);
        }
    }

    public void sendEnrollmentConfirmation(Student student) {
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");

            helper.setFrom(fromEmail);
            helper.setTo(student.getEmail());
            helper.setSubject("Enrollment Confirmation - " + courseName);

            String htmlContent = buildEnrollmentEmailContent(student);
            helper.setText(htmlContent, true);

            mailSender.send(message);
        } catch (MessagingException e) {
            throw new RuntimeException("Failed to send enrollment email", e);
        }
    }

    private String buildOtpEmailContent(String otp) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background: #007bff; color: white; padding: 20px; text-align: center; }
                    .content { background: #f4f4f4; padding: 30px; }
                    .otp-box { background: white; padding: 20px; text-align: center; font-size: 32px; 
                              font-weight: bold; letter-spacing: 5px; color: #007bff; margin: 20px 0; }
                    .footer { text-align: center; padding: 20px; color: #666; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>Email Verification</h1>
                    </div>
                    <div class="content">
                        <h2>Verify Your Email Address</h2>
                        <p>Thank you for registering for our Java Full Stack Development course!</p>
                        <p>Please use the OTP code below to verify your email address:</p>
                        <div class="otp-box">%s</div>
                        <p><strong>Note:</strong> This OTP is valid for 10 minutes only.</p>
                        <p>If you didn't request this, please ignore this email.</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2024 Student Enrollment System. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(otp);
    }

    private String buildEnrollmentEmailContent(Student student) {
        return """
            <!DOCTYPE html>
            <html>
            <head>
                <style>
                    body { font-family: Arial, sans-serif; line-height: 1.6; color: #333; }
                    .container { max-width: 600px; margin: 0 auto; padding: 20px; }
                    .header { background: #28a745; color: white; padding: 20px; text-align: center; }
                    .content { background: #f4f4f4; padding: 30px; }
                    .course-details { background: white; padding: 20px; margin: 20px 0; }
                    .detail-row { padding: 10px 0; border-bottom: 1px solid #ddd; }
                    .meet-link { background: #007bff; color: white; padding: 15px; text-align: center; 
                                 margin: 20px 0; border-radius: 5px; }
                    .meet-link a { color: white; text-decoration: none; font-weight: bold; }
                    .footer { text-align: center; padding: 20px; color: #666; font-size: 12px; }
                </style>
            </head>
            <body>
                <div class="container">
                    <div class="header">
                        <h1>🎉 Enrollment Successful!</h1>
                    </div>
                    <div class="content">
                        <h2>Welcome, %s!</h2>
                        <p>Congratulations! Your payment has been successfully processed and you are now enrolled in our course.</p>
                        
                        <div class="course-details">
                            <h3>Course Details</h3>
                            <div class="detail-row">
                                <strong>Course Name:</strong> %s
                            </div>
                            <div class="detail-row">
                                <strong>Duration:</strong> %s
                            </div>
                            <div class="detail-row">
                                <strong>Enrollment Date:</strong> %s
                            </div>
                            <div class="detail-row">
                                <strong>Payment ID:</strong> %s
                            </div>
                        </div>
                        
                        <div class="meet-link">
                            <p><strong>Join Your Course Here:</strong></p>
                            <a href="%s" target="_blank">Click to Join Google Meet</a>
                        </div>
                        
                        <p><strong>Important Information:</strong></p>
                        <ul>
                            <li>Please save this email for your records</li>
                            <li>You can join the course using the Google Meet link above</li>
                            <li>Course materials will be shared during the sessions</li>
                            <li>For any queries, please contact our support team</li>
                        </ul>
                        
                        <p>We're excited to have you on this learning journey!</p>
                    </div>
                    <div class="footer">
                        <p>&copy; 2024 Student Enrollment System. All rights reserved.</p>
                    </div>
                </div>
            </body>
            </html>
            """.formatted(
                student.getFullName(),
                courseName,
                courseDuration,
                student.getEnrollmentDate().toLocalDate(),
                student.getRazorpayPaymentId(),
                meetLink
        );
    }
}
