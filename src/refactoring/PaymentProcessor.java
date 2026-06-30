package com.rikkei.enrollment.payment;

public interface PaymentProcessor {
    boolean supports(String paymentType);
    void process(double amount);
}
