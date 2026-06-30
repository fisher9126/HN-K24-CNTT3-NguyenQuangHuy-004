package com.rikkei.enrollment.discount;

public class AlumniDiscount implements DiscountStrategy {

    @Override
    public boolean supports(String couponCode) {
        return "ALUMNI".equals(couponCode);
    }

    @Override
    public double apply(double originalFee) {
        return originalFee - 500000; // Giảm trực tiếp 500,000 VND
    }
}
