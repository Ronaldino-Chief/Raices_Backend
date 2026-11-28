package com.raices.dto;

public enum PassportLevel {
    VISITOR,
    EXPLORER,
    CONNOISSEUR,
    CULTURAL_AMBASSADOR;

    public static PassportLevel fromTotalEarnedPoints(long totalEarnedPoints) {
        if (totalEarnedPoints >= 100) {
            return CULTURAL_AMBASSADOR;
        }
        if (totalEarnedPoints >= 60) {
            return CONNOISSEUR;
        }
        if (totalEarnedPoints >= 30) {
            return EXPLORER;
        }
        return VISITOR;
    }
}
