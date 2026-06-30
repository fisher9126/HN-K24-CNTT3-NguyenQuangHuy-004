package com.rikkei.enrollment.payment;

public class StripePaymentProcessor implements PaymentProcessor {

    @Override
    public boolean supports(String paymentType) {
        return "STRIPE".equals(paymentType);
    }

    @Override
    public void process(double amount) {
        System.out.println("Processing international card via Stripe: " + amount + " VND");
    }
}
