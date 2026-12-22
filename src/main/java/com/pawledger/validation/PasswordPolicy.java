package com.pawledger.validation;

import com.pawledger.common.error.ErrorCode;
import com.pawledger.common.error.FieldViolation;
import com.pawledger.config.AppProperties;
import java.util.List;

/**
 * Checks passwords against the configured policy.
 */
public final class PasswordPolicy {

    /**
     * Creates a policy checker.
     */
    public PasswordPolicy() {
    }

    /**
     * Adds a violation when the password misses a configured rule.
     *
     * @param field API field name
     * @param password raw password, possibly null
     * @param input configured limits
     * @param violations collector
     */
    public void check(String field, String password, AppProperties.Input input, List<FieldViolation> violations) {
        if (password == null || password.isBlank()) {
            violations.add(new FieldViolation(field, ErrorCode.REQUIRED));
            return;
        }
        if (password.length() < input.passwordMinLength() || password.length() > input.passwordMaxLength()) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_PASSWORD));
            return;
        }
        if (input.passwordRequireUpper() && !containsUpper(password)) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_PASSWORD));
            return;
        }
        if (input.passwordRequireLower() && !containsLower(password)) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_PASSWORD));
            return;
        }
        if (input.passwordRequireDigit() && !containsDigit(password)) {
            violations.add(new FieldViolation(field, ErrorCode.INVALID_PASSWORD));
        }
    }

    /**
     * Returns whether the password contains an uppercase letter.
     *
     * @param password password
     * @return true when an uppercase letter is present
     */
    public boolean containsUpper(String password) {
        for (int index = 0; index < password.length(); index++) {
            if (Character.isUpperCase(password.charAt(index))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether the password contains a lowercase letter.
     *
     * @param password password
     * @return true when a lowercase letter is present
     */
    public boolean containsLower(String password) {
        for (int index = 0; index < password.length(); index++) {
            if (Character.isLowerCase(password.charAt(index))) {
                return true;
            }
        }
        return false;
    }

    /**
     * Returns whether the password contains a digit.
     *
     * @param password password
     * @return true when a digit is present
     */
    public boolean containsDigit(String password) {
        for (int index = 0; index < password.length(); index++) {
            if (Character.isDigit(password.charAt(index))) {
                return true;
            }
        }
        return false;
    }
}
