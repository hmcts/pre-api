package uk.gov.hmcts.reform.preapi.utils;

import org.junit.jupiter.api.Test;

import java.net.SocketTimeoutException;
import java.net.UnknownHostException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ExceptionUtilsTest {

    @Test
    void shouldClassifyTimeoutException() {
        assertEquals(
            "timeout",
            ExceptionUtils.classify(new SocketTimeoutException("timed out"))
        );
    }

    @Test
    void shouldClassifyConnectionException() {
        assertEquals(
            "connection",
            ExceptionUtils.classify(new UnknownHostException("cannot resolve host"))
        );
    }

    @Test
    void shouldClassifyFeignExceptionAsHttpError() {
        assertEquals(
            "http_error",
            ExceptionUtils.classify(new FeignClientException("bad gateway"))
        );
    }

    @Test
    void shouldClassifyUnexpectedException() {
        assertEquals(
            "unexpected_error",
            ExceptionUtils.classify(new IllegalStateException("boom"))
        );
    }

    @Test
    void shouldReturnDefaultMessageWhenExceptionMessageIsNull() {
        assertEquals(
            "<no exception message>",
            ExceptionUtils.message(new RuntimeException((String) null))
        );
    }

    @Test
    void shouldReturnExceptionMessageWhenPresent() {
        assertEquals(
            "something went wrong",
            ExceptionUtils.message(new RuntimeException("something went wrong"))
        );
    }

    private static class FeignClientException extends RuntimeException {
        FeignClientException(String message) {
            super(message);
        }
    }
}
