package com.rikkei.enrollment.payment;

public class BankTransferPaymentProcessor implements PaymentProcessor {

    @Override
    public boolean supports(String paymentType) {
        return "BANK_TRANSFER".equals(paymentType);
    }

    @Override
    public void process(double amount) {
        System.out.println("Waiting for manual bank transfer confirmation: " + amount + " VND");
    }
}
