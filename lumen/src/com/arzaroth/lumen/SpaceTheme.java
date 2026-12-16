package com.arzaroth.lumen;

import android.content.Context;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The night sky: stars, the Milky Way, nebulae and meteors, with the logo dancing among them or under fireworks. */
final class SpaceTheme implements Theme {
    private static final List<Option> OPTIONS = Collections.unmodifiableList(Arrays.asList(
            new Option(Prefs.METEORS, R.string.meteors, Prefs.METEORS_DEFAULT, R.string.meteors_off, R.string.meteors_few, R.string.meteors_shower, R.string.meteors_storm),
            new Option(Prefs.TURN, R.string.sky_rotation, 0, R.string.off, R.string.on),
            new Option(Prefs.NEBULA, R.string.nebula, 0, R.string.on, R.string.off),
            new Option(Prefs.REAL_SKY, R.string.real_sky, 0, R.string.off, R.string.on)));

    static final SpaceTheme SPACE = new SpaceTheme("space", R.string.theme_space, Stage.COSMOS);
    static final SpaceTheme FIREWORKS = new SpaceTheme("fireworks", R.string.theme_fireworks, Stage.FIREWORKS);

    private final String id;
    private final int name, choreography;

    private SpaceTheme(String id, int name, int choreography) {
        this.id = id;
        this.name = name;
        this.choreography = choreography;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public String name(Context context) {
        return context.getString(name);
    }

    @Override
    public Backdrop backdrop(Context context, float scale) {
        return new Cosmos(scale, context);
    }

    @Override
    public int choreography() {
        return choreography;
    }

    @Override
    public List<Option> options() {
        return OPTIONS;
    }
}
