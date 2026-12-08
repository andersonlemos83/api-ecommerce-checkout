package br.com.alc.ecommerce.checkout.core.util;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public final class DateUtil {

    private static final DateTimeFormatter ISO_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final DateTimeFormatter SEQUENCE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private DateUtil() {
    }

    public static String format(LocalDateTime date) {
        return date.format(ISO_FORMATTER);
    }

    public static String createSequence(LocalDateTime date) {
        return date.format(SEQUENCE_FORMATTER);
    }
}