package com.rikkei.enrollment.notification;

public class EmailNotificationService implements NotificationService {

    @Override
    public void sendEnrollmentNotification(String studentName, String courseName) {
        System.out.println("Sending welcome email to " + studentName + " for course: " + courseName);
    }
}
