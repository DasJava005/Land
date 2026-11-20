package com.github.DasJava.land;

public class LandLoadException extends RuntimeException {
    public LandLoadException() {
        super("Land loading was cancelled...");
    }

}
