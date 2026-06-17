package com.dictionary.exception;

/**
 * 词典业务自定义异常
 */
public class DictionaryException extends Exception {

    private int errorCode;

    public static final int ERR_WORD_EXISTS = 1001;
    public static final int ERR_WORD_NOT_FOUND = 1002;
    public static final int ERR_INVALID_INPUT = 1003;
    public static final int ERR_FILE_IO = 1004;
    public static final int ERR_INVALID_FORMAT = 1005;
    public static final int ERR_LIBRARY_NOT_FOUND = 1006;

    public DictionaryException(String message) {
        super(message);
        this.errorCode = 0;
    }

    public DictionaryException(String message, int errorCode) {
        super(message);
        this.errorCode = errorCode;
    }

    public DictionaryException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = 0;
    }

    public DictionaryException(String message, int errorCode, Throwable cause) {
        super(message, cause);
        this.errorCode = errorCode;
    }

    public int getErrorCode() {
        return errorCode;
    }

    @Override
    public String toString() {
        return "DictionaryException{" +
                "errorCode=" + errorCode +
                ", message='" + getMessage() + '\'' +
                '}';
    }
}
