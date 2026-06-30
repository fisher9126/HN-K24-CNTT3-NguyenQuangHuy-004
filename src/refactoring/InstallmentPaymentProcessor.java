package com.rikkei.enrollment.payment;

public class InstallmentPaymentProcessor implements PaymentProcessor {

    @Override
    public boolean supports(String paymentType) {
        return "INSTALLMENT".equals(paymentType);
    }

    @Override
    public void process(double amount) {
        int months = 3;
        double monthlyPayment = amount / months;
        System.out.println("Processing installment payment: " + months + " months x " + monthlyPayment + " VND");
    }
}
