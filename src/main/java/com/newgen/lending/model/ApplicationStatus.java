package com.newgen.lending.model;

import java.util.EnumSet;
import java.util.Set;

public enum ApplicationStatus {
    DRAFT,
    UNDER_REVIEW,
    CREDIT_APPROVAL,
    APPROVED,
    REJECTED,
    DISBURSED,
    CORE_BANKING_PUSH,
    EXIT;

    public boolean isActiveForDuplicateCheck() {
        return this == DRAFT
                || this == UNDER_REVIEW
                || this == CREDIT_APPROVAL
                || this == APPROVED;
    }

    public boolean isTerminal() {
        return this == REJECTED || this == EXIT;
    }

    public boolean canTransitionTo(ApplicationStatus target) {
        return switch (this) {
            case DRAFT -> EnumSet.of(UNDER_REVIEW, REJECTED).contains(target);
            case UNDER_REVIEW -> EnumSet.of(CREDIT_APPROVAL, REJECTED).contains(target);
            case CREDIT_APPROVAL -> EnumSet.of(APPROVED, REJECTED).contains(target);
            case APPROVED -> target == DISBURSED;
            case DISBURSED -> target == CORE_BANKING_PUSH;
            case CORE_BANKING_PUSH -> target == EXIT;
            case REJECTED, EXIT -> false;
        };
    }

    public static Set<ApplicationStatus> activeStatuses() {
        return EnumSet.of(DRAFT, UNDER_REVIEW, CREDIT_APPROVAL, APPROVED);
    }
}
