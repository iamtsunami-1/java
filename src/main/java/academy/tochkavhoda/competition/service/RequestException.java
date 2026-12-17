package academy.tochkavhoda.competition.service;

final class RequestException extends RuntimeException {
    private final ErrorCode code;

    RequestException(ErrorCode code, Object... arguments) {
        super(code.describe(arguments));
        this.code = code;
    }

    ErrorCode getCode() {
        return code;
    }
}
