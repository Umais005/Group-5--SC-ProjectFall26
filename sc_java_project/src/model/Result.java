package model;

import java.util.regex.Pattern;

/** Outcome object returned by controllers to views. */
public final class Result {
    public final boolean ok;
    public final String code, message;
    public final Object data;

    private Result(boolean ok, String code, String message, Object data) {
        this.ok = ok;
        this.code = code;
        this.message = message;
        this.data = data;
    }

    public static Result ok(String message) { return new Result(true, "OK", message, null); }
    public static Result ok(String message, Object data) { return new Result(true, "OK", message, data); }
    public static Result fail(String message) { return new Result(false, "ERROR", message, null); }
    public static Result fail(String code, String message) { return new Result(false, code, message, null); }
}

