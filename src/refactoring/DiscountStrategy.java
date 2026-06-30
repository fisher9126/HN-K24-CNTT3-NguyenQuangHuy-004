package com.rikkei.enrollment.discount;

public interface DiscountStrategy {
    boolean supports(String couponCode);
    double apply(double originalFee);
}
