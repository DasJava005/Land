package com.github.DasJava.land.gson;

import com.google.gson.Gson;
import com.github.DasJava.land.gson.adapters.InstantTypeAdapter;

import java.time.Instant;

public final class GsonProvider {

    private GsonProvider() {}

    public static Gson instance = new Gson().newBuilder()
            .registerTypeAdapter(Instant.class, new InstantTypeAdapter())
            .setPrettyPrinting()
            .create();

}
