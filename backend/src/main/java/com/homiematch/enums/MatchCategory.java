package com.homiematch.enums;

public enum MatchCategory {
    EXCELLENT, GOOD, AVERAGE, POOR;

    /** Maps a 0-100 compatibility score to a match category band. */
    public static MatchCategory fromScore(int score) {
        if (score >= 80) return EXCELLENT;
        if (score >= 60) return GOOD;
        if (score >= 40) return AVERAGE;
        return POOR;
    }
}
