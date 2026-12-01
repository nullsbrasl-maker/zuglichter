package de.pau.zuglichter.client;

import java.util.ArrayList;
import java.util.List;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.client.settings.IKeyConflictContext;

/** Eigene, frei belegbare Tasten fuer die Bewegung der Free Cam. */
public final class KameraTasten {
    /** Nur in der Free Cam aktiv, damit die Pfeile sonst fuer die Blinker frei bleiben. */
    private static final IKeyConflictContext NUR_KAMERA = new IKeyConflictContext() {
        @Override
        public boolean isActive() {
            return FreieKamera.aktiv() && Minecraft.getInstance().screen == null;
        }

        @Override
        public boolean conflicts(IKeyConflictContext anderer) {
            return this == anderer;
        }
    };

    static final List<KeyMapping> ALLE = new ArrayList<>();

    static final KeyMapping VOR = taste("cam_vor", GLFW.GLFW_KEY_UP);
    static final KeyMapping ZURUECK = taste("cam_zurueck", GLFW.GLFW_KEY_DOWN);
    static final KeyMapping LINKS = taste("cam_links", GLFW.GLFW_KEY_LEFT);
    static final KeyMapping RECHTS = taste("cam_rechts", GLFW.GLFW_KEY_RIGHT);
    static final KeyMapping HOCH = taste("cam_hoch", GLFW.GLFW_KEY_PAGE_UP);
    static final KeyMapping RUNTER = taste("cam_runter", GLFW.GLFW_KEY_PAGE_DOWN);

    static final KeyMapping PUNKT = taste("cam_punkt", GLFW.GLFW_KEY_COMMA);
    static final KeyMapping FAHRT = taste("cam_fahrt", GLFW.GLFW_KEY_PERIOD);
    // Ruecktaste: "-" waere auf deutschen Tastaturen zugleich Minecrafts Befehlstaste.
    static final KeyMapping LOESCHEN = taste("cam_loeschen", GLFW.GLFW_KEY_BACKSPACE);
    static final KeyMapping ZIELEN = taste("cam_zielen", GLFW.GLFW_KEY_O);

    private static KeyMapping taste(String name, int code) {
        KeyMapping mapping = new KeyMapping("key.zuglichter." + name,
            NUR_KAMERA, InputConstants.Type.KEYSYM, code, "key.categories.zuglichter_kamera");
        ALLE.add(mapping);
        return mapping;
    }

    /**
     * Fragt die Taste direkt ab. So funktioniert die Kamera auch dann, wenn dieselbe
     * Taste noch eine zweite Belegung hat.
     */
    static boolean gedrueckt(KeyMapping mapping) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen != null || mapping.isUnbound())
            return false;
        InputConstants.Key taste = mapping.getKey();
        if (taste.getType() == InputConstants.Type.KEYSYM)
            return InputConstants.isKeyDown(mc.getWindow().getWindow(), taste.getValue());
        return mapping.isDown();
    }

    /** Liegt diese andere Belegung auf einer Taste, die gerade die Kamera steuert? */
    static boolean belegtVonKamera(KeyMapping andere) {
        return FreieKamera.aktiv() && !andere.isUnbound()
            && ALLE.stream().anyMatch(k -> k.getKey().equals(andere.getKey()));
    }

    private KameraTasten() {}
}
