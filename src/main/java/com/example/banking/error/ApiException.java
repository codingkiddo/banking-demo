package com.example.banking.error;

import org.springframework.http.HttpStatus;

public class ApiException extends RuntimeException {
  private final String code;
  private final HttpStatus status;
  private final Object[] args;

  public ApiException(String code, HttpStatus status, String message, Object... args) {
    super(message);
    this.code = code;
    this.status = status;
    this.args = args == null ? new Object[0] : args;
  }

  public String getCode() { return code; }
  public HttpStatus getStatus() { return status; }
  public Object[] getArgs() { return args; }

  public static ApiException badRequest(String code, Object... args) {
    return new ApiException(code, HttpStatus.BAD_REQUEST, "Bad request", args);
  }

  public static ApiException notFound(String code, Object... args) {
    return new ApiException(code, HttpStatus.NOT_FOUND, "Not found", args);
  }

  public static ApiException conflict(String code, Object... args) {
    return new ApiException(code, HttpStatus.CONFLICT, "Conflict", args);
  }
}
