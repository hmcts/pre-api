package uk.gov.hmcts.reform.preapi.utils;

import java.util.Locale;

public final class ExceptionUtils {
    private ExceptionUtils() {
    }

    public static String classify(Exception exception) {
        String simpleName = exception.getClass().getSimpleName().toLowerCase(Locale.ROOT);

        if (simpleName.contains("timeout")) {
            return "timeout";
        }
        if (simpleName.contains("connect")
                || simpleName.contains("socket")
                || simpleName.contains("unknownhost")) {
            return "connection";
        }
        if (simpleName.contains("feign")) {
            return "http_error";
        }
        return "unexpected_error";
    }

    public static String message(Exception exception) {
        return exception.getMessage() == null ? "<no exception message>" : exception.getMessage();
    }
}
