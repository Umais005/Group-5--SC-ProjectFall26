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

/** Services: payment and notification adapters (Adapter pattern). Each nested class was a separate file before; they are grouped to keep the number of files small. */
public final class Services {
    // ============================================================================
    // ADAPTER PATTERN - third-party services wrapped behind our own interfaces
    // ============================================================================
    public static class CardDetails {
        public final String number, expiry, cvv;
        public CardDetails(String number, String expiry, String cvv) {
            this.number = number;
            this.expiry = expiry;
            this.cvv = cvv;
        }
    }


    public static class PaymentResult {
        public final boolean success;
        public final String message;
        public PaymentResult(boolean success, String message) {
            this.success = success;
            this.message = message;
        }
    }


    /** Target interface the domain expects. */
    public interface PaymentGatewayAdapter {
        PaymentResult charge(BigDecimal amount, CardDetails card);
    }


    /** Third-party class that we cannot change: different method names and units. */
    public static class ThirdPartyPaymentGateway {
        public static boolean simulateInsufficientFunds = false;       // used by the demo (Exception: payment fails)

        public int makeCharge(long amountInPaisa, String cardToken) {
            if (cardToken == null || cardToken.length() < 8) return 400;
            if (simulateInsufficientFunds) return 402;
            return 200;
        }
    }


    /** Adapter: translates our call into the gateway's call and its codes into a PaymentResult. */
    public static class PaymentGatewayAdapterImpl implements PaymentGatewayAdapter {
        private final ThirdPartyPaymentGateway gateway = new ThirdPartyPaymentGateway();

        @Override
        public PaymentResult charge(BigDecimal amount, CardDetails card) {
            long paisa = amount.multiply(new BigDecimal(100)).longValue();
            int code = gateway.makeCharge(paisa, "tok_" + card.number);
            switch (code) {
                case 200: return new PaymentResult(true, "Payment accepted.");
                case 402: return new PaymentResult(false, "Payment failed: insufficient funds.");
                default:  return new PaymentResult(false, "Payment failed: card was declined.");
            }
        }
    }


    public interface NotificationAdapter {
        /** Sends by email, or by SMS when there is no email; returns where it was sent. */
        String send(String email, String phone, String message);
    }


    public static class ThirdPartyMessenger {
        public final List<String> outbox = new ArrayList<>();
        public void sendEmail(String to, String subject, String body) { outbox.add("EMAIL to " + to + ": " + subject); }
        public void sendSms(String number, String text) { outbox.add("SMS to " + number + ": " + text); }
    }


    public static class EmailSmsAdapter implements NotificationAdapter {
        private final ThirdPartyMessenger messenger = new ThirdPartyMessenger();

        @Override
        public String send(String email, String phone, String message) {
            if (email != null && !email.trim().isEmpty()) {
                messenger.sendEmail(email, "Eco-Drive notification", message);
                return "email " + email;
            }
            messenger.sendSms(phone, message);
            return "SMS " + phone;
        }
    }


    public static class ServicesFactory {
        private static final PaymentGatewayAdapter PAYMENT = new PaymentGatewayAdapterImpl();
        private static final NotificationAdapter NOTIFIER = new EmailSmsAdapter();
        public static PaymentGatewayAdapter getPaymentAdapter() { return PAYMENT; }
        public static NotificationAdapter getNotificationAdapter() { return NOTIFIER; }
        private ServicesFactory() { }
    }


    // ============================================================================
    // RESULT OBJECTS RETURNED BY THE FACADE
    // ============================================================================
    public static class PaymentFailedException extends RuntimeException {
        public PaymentFailedException(String message) { super(message); }
    }

}
