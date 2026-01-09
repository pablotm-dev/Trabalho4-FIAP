package br.com.pablo.techchallenge.model;

public enum Urgency {
    HIGH,
    MEDIUM,
    LOW;

    public static Urgency fromScore(int score) {
        if (score <= 3) {
            return HIGH;
        } else if (score <= 6) {
            return MEDIUM;
        } else {
            return LOW;
        }
    }
}
