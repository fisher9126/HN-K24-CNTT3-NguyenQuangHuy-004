package com.rikkei.enrollment.discount;

public class EarlyBirdDiscount implements DiscountStrategy {

    @Override
    public boolean supports(String couponCode) {
        return "EARLYBIRD".equals(couponCode);
    }

    @Override
    public double apply(double originalFee) {
        return originalFee * 0.7; // Giảm 30%
    }
}
