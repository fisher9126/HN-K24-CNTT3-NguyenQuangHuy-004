package com.rikkei.enrollment;

import com.rikkei.enrollment.discount.DiscountStrategy;
import com.rikkei.enrollment.payment.PaymentProcessor;
import com.rikkei.enrollment.notification.NotificationService;

import java.util.List;

public class EnrollmentService {

    private final List<DiscountStrategy> discountStrategies;
    private final List<PaymentProcessor> paymentProcessors;
    private final NotificationService notificationService;

    public EnrollmentService(List<DiscountStrategy> discountStrategies,
                             List<PaymentProcessor> paymentProcessors,
                             NotificationService notificationService) {
        this.discountStrategies = discountStrategies;
        this.paymentProcessors = paymentProcessors;
        this.notificationService = notificationService;
    }

    public Enrollment enroll(Student student, Course course, String coupon, String paymentType) {
        // 1. Tính học phí sau khuyến mãi
        double fee = calculateFee(course.getPrice(), coupon);

        // 2. Xử lý thanh toán
        processPayment(paymentType, fee);

        // 3. Cấp quyền truy cập
        student.addAccess(course.getId());

        // 4. Gửi thông báo
        notificationService.sendEnrollmentNotification(student.getName(), course.getName());

        return new Enrollment(student, course, fee);
    }

    private double calculateFee(double originalFee, String coupon) {
        if (coupon == null) {
            return originalFee;
        }
        return discountStrategies.stream()
                .filter(strategy -> strategy.supports(coupon))
                .findFirst()
                .map(strategy -> strategy.apply(originalFee))
                .orElse(originalFee);
    }

    private void processPayment(String paymentType, double amount) {
        PaymentProcessor processor = paymentProcessors.stream()
                .filter(p -> p.supports(paymentType))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Unsupported payment method: " + paymentType));
        processor.process(amount);
    }
}
