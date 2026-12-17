package academy.tochkavhoda.competition.service;

import academy.tochkavhoda.competition.dto.request.GrantRequests.DirectionFilter;

import java.math.BigDecimal;
import java.text.Normalizer;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

final class Inputs {
    private static final Pattern LOGIN = Pattern.compile("[a-zA-Z0-9._-]{3,40}");
    private static final Pattern WHITESPACE = Pattern.compile("(?U)\\s+");
    private static final BigDecimal MAX_AMOUNT = new BigDecimal("999999999999999.99");

    private Inputs() {}

    static String text(String value, String field, int maxLength) {
        if (value == null || value.isBlank() || value.strip().length() > maxLength) {
            throw new RequestException(ErrorCode.INVALID_TEXT, field, maxLength);
        }
        return value.strip();
    }

    static String name(String value, String field, int maxLength) {
        String normalized = value == null ? "" : Normalizer.normalize(value, Normalizer.Form.NFC);
        return text(WHITESPACE.matcher(normalized).replaceAll(" "), field, maxLength);
    }

    static String login(String value) {
        if (value == null || !LOGIN.matcher(value.strip()).matches()) {
            throw new RequestException(ErrorCode.INVALID_LOGIN);
        }
        return value.strip().toLowerCase(Locale.ROOT);
    }

    static String password(String value) {
        if (value == null || value.isBlank() || value.length() < 8 || value.length() > 128) {
            throw new RequestException(ErrorCode.INVALID_PASSWORD);
        }
        return value;
    }

    static Set<String> directions(List<String> values) {
        if (values == null || values.isEmpty()) {
            throw new RequestException(ErrorCode.MISSING_DIRECTIONS);
        }
        Set<String> result = new LinkedHashSet<>();
        for (String value : values) {
            result.add(name(value, "directions", 100).toLowerCase(Locale.ROOT));
        }
        return Collections.unmodifiableSet(result);
    }

    static Set<String> directionFilter(String json) {
        if (json == null || json.isBlank()) {
            return Set.of();
        }
        List<String> values = JsonExchange.read(json, DirectionFilter.class).directions();
        return values == null || values.isEmpty() ? Set.of() : directions(values);
    }

    static BigDecimal amount(BigDecimal value) {
        if (value == null || value.signum() <= 0 || value.compareTo(MAX_AMOUNT) > 0
                || value.stripTrailingZeros().scale() > 2) {
            throw new RequestException(ErrorCode.INVALID_AMOUNT);
        }
        return value.setScale(2);
    }

    static UUID applicationId(String value) {
        if (value == null || value.length() != 36) {
            throw new RequestException(ErrorCode.INVALID_APPLICATION_ID);
        }
        try {
            UUID id = UUID.fromString(value);
            if (!id.toString().equalsIgnoreCase(value)) {
                throw new RequestException(ErrorCode.INVALID_APPLICATION_ID);
            }
            return id;
        } catch (IllegalArgumentException e) {
            throw new RequestException(ErrorCode.INVALID_APPLICATION_ID);
        }
    }
}
