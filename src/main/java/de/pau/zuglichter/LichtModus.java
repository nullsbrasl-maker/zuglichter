package de.pau.zuglichter;

import net.minecraft.util.StringRepresentable;

public enum LichtModus implements StringRepresentable {
    AUS("aus"), AN("an"), FERN("fern");

    private final String name;

    LichtModus(String name) {
        this.name = name;
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
