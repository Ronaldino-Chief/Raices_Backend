package com.raices.exception;

/**
 * Uniform JSON error payload agreed with Flutter client.
 */
public record ErrorResponse(String code, String message) {
}
