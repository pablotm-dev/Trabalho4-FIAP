package br.com.pablo.techchallenge.util;

public class Env {

    public static String get(String key) {
        String value = System.getenv(key);
        return value != null ? value : "";
    }

    public static boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    public static boolean has(String key) {
        return !isBlank(get(key));
    }
}
