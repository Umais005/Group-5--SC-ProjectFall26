package model;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import model.Events.Event;
import model.Support.Status;
import model.Users.User;

/** Registrations: registrations, payments and certificates. Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class Registrations {
    public static class Registration {
        public String registrationNo;
        public LocalDate registrationDate;
        public String status;
        public User member;                        // association (stays a User after the group is retired)
        public Event event;                        // association
        public Payment payment;                    // composition: payment belongs to the registration
        public String confirmationSentVia = "";

        public Registration(String registrationNo, LocalDate registrationDate, String status,
                     User member, Event event, Payment payment) {
            this.registrationNo = registrationNo;
            this.registrationDate = registrationDate;
            this.status = status;
            this.member = member;
            this.event = event;
            this.payment = payment;
        }

        /** Event cancelled: the registration is cancelled and a paid fee is refunded. */
        public void cancel() {
            status = "Cancelled";
            if (Status.PAID.equals(payment.status) && payment.paymentAmount.signum() > 0) {
                payment.status = Status.REFUNDED;
                member.receive("Refund of Rs. " + payment.paymentAmount.toPlainString() + " issued for '" + event.eventName + "'.");
            }
        }

        public String getReceipt() {
            return "RECEIPT " + payment.receiptNo + "\n"
                    + "Registration No : " + registrationNo + "\n"
                    + "Member          : " + member.name + "\n"
                    + "Event           : " + event.eventName + " (" + event.eventDate + ")\n"
                    + "Amount          : Rs. " + payment.paymentAmount.toPlainString() + "\n"
                    + "Payment method  : " + payment.paymentMethod + "  [" + payment.status + "]\n"
                    + "Date            : " + registrationDate;
        }
    }


    // ============================================================================
    // REGISTRATION AND PAYMENT (composition)
    // ============================================================================
    public static class Payment {
        public Integer paymentID;
        public BigDecimal paymentAmount;
        public LocalDate paymentDate;
        public String paymentMethod;
        public String status = Status.PENDING;
        public String receiptNo;

        public Payment(Integer paymentID, BigDecimal paymentAmount, LocalDate paymentDate, String paymentMethod) {
            this.paymentID = paymentID;
            this.paymentAmount = paymentAmount;
            this.paymentDate = paymentDate;
            this.paymentMethod = paymentMethod;
        }
    }


    public static class Certificate {
        public Integer certificateID;
        public String certificateType;
        public LocalDate issueDate;
        public User holder;
        public Event event;

        public Certificate(Integer certificateID, String certificateType, LocalDate issueDate, User holder, Event event) {
            this.certificateID = certificateID;
            this.certificateType = certificateType;
            this.issueDate = issueDate;
            this.holder = holder;
            this.event = event;
        }
    }

}
