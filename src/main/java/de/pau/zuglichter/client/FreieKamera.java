package de.pau.zuglichter.client;

import java.util.Comparator;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;

import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Marker;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Freie Kamera zum Filmen. Die Spielfigur bleibt mit WASD steuerbar. Die Kamera ist eine
 * Hilfs-Entity, die nur auf dem eigenen PC existiert und nie in die Welt eingefuegt wird.
 */
public final class FreieKamera {
    private static Marker kamera;
    private static AbstractContraptionEntity ziel;
    private static Vec3 abstand = Vec3.ZERO;
    private static Vec3 schwung = Vec3.ZERO;
    private static double tempo = 0.5;
    private static double zoom = 1.0;
    private static boolean weich;

    /** Zug, den die Kamera im Blick behaelt. */
    private static AbstractContraptionEntity blickZiel;
    /** Eigene Blickrichtung bei Kamerafahrt und Anvisieren, sonst bestimmt die Maus. */
    private static boolean eigenerBlick;
    private static float blickYaw;
    private static float blickPitch;
    private static float altBlickYaw;
    private static float altBlickPitch;

    // Einstellungen, die beim Beenden wiederhergestellt werden
    private static boolean altHud;
    private static boolean altKino;
    private static CameraType altAnsicht;

    private FreieKamera() {}

    public static boolean aktiv() {
        return kamera != null;
    }

    public static void registrieren() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> beenden());
        // Beim Filmen nichts abbauen, setzen oder schlagen
        NeoForge.EVENT_BUS.addListener(InputEvent.InteractionKeyMappingTriggered.class, e -> {
            if (aktiv()) {
                e.setSwingHand(false);
                e.setCanceled(true);
            }
        });
        NeoForge.EVENT_BUS.addListener(InputEvent.MouseScrollingEvent.class, FreieKamera::mausrad);
        NeoForge.EVENT_BUS.addListener(RenderHandEvent.class, e -> {
            if (aktiv())
                e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener(ViewportEvent.ComputeCameraAngles.class, e -> {
            LocalPlayer spieler = Minecraft.getInstance().player;
            if (aktiv() && spieler != null) {
                float anteil = (float) e.getPartialTick();
                if (eigenerBlick) {
                    e.setYaw(Mth.rotLerp(anteil, altBlickYaw, blickYaw));
                    e.setPitch(Mth.lerp(anteil, altBlickPitch, blickPitch));
                } else {
                    e.setYaw(spieler.getViewYRot(anteil));
                    e.setPitch(spieler.getViewXRot(anteil));
                }
            }
        });
        NeoForge.EVENT_BUS.addListener(ViewportEvent.ComputeFov.class, e -> {
            if (aktiv() && e.usedConfiguredFov())
                e.setFOV(e.getFOV() / zoom);
        });
    }

    /** Auf fremden Servern nur im Kreativ- oder Zuschauermodus oder als Operator. */
    private static boolean erlaubt(Minecraft mc) {
        return mc.hasSingleplayerServer() || mc.player.isCreative() || mc.player.isSpectator()
            || mc.player.hasPermissions(2);
    }

    private static void melden(String schluessel) {
        Minecraft.getInstance().player.displayClientMessage(Component.translatable(schluessel), true);
    }

    public static void umschalten() {
        Minecraft mc = Minecraft.getInstance();
        if (aktiv()) {
            beenden();
            melden("meldung.zuglichter.kamera_aus");
            return;
        }
        if (mc.player == null || mc.level == null)
            return;
        if (!erlaubt(mc)) {
            melden("meldung.zuglichter.kamera_verboten");
            return;
        }
        melden("meldung.zuglichter.kamera_an");

        Options optionen = mc.options;
        altHud = optionen.hideGui;
        altKino = optionen.smoothCamera;
        altAnsicht = optionen.getCameraType();

        Vec3 start = mc.player.getEyePosition();
        kamera = new Marker(EntityType.MARKER, mc.level);
        kamera.setPos(start.x, start.y, start.z);
        merken();
        ziel = null;
        schwung = Vec3.ZERO;
        zoom = 1.0;

        optionen.setCameraType(CameraType.FIRST_PERSON);
        optionen.hideGui = true;
        optionen.smoothCamera = weich;
        mc.setCameraEntity(kamera);
    }

    public static void beenden() {
        if (!aktiv())
            return;
        Minecraft mc = Minecraft.getInstance();
        kamera = null;
        ziel = null;
        blickZiel = null;
        eigenerBlick = false;
        Kamerafahrt.anhalten();
        mc.options.hideGui = altHud;
        mc.options.smoothCamera = altKino;
        mc.options.setCameraType(altAnsicht);
        if (mc.player != null) {
            mc.setCameraEntity(mc.player);
        }
    }

    public static void verfolgen() {
        if (!aktiv()) {
            melden("meldung.zuglichter.erst_kamera");
            return;
        }
        if (ziel != null) {
            ziel = null;
            melden("meldung.zuglichter.verfolgen_aus");
            return;
        }
        Kamerafahrt.anhalten();
        ziel = naechsterZug();
        if (ziel == null) {
            melden("meldung.zuglichter.nichts_zu_verfolgen");
            return;
        }
        abstand = kamera.position().subtract(ziel.position());
        melden("meldung.zuglichter.verfolgen_an");
    }

    public static void weich() {
        weich = !weich;
        if (aktiv())
            Minecraft.getInstance().options.smoothCamera = weich;
        melden(weich ? "meldung.zuglichter.weich_an" : "meldung.zuglichter.weich_aus");
    }

    // ---------------------------------------------------------------- Kamerafahrt und Anvisieren

    private static float kameraYaw() {
        return eigenerBlick ? blickYaw : Minecraft.getInstance().player.getYRot();
    }

    private static float kameraPitch() {
        return eigenerBlick ? blickPitch : Minecraft.getInstance().player.getXRot();
    }

    private static void blickSetzen(float yaw, float pitch) {
        if (!eigenerBlick) {
            blickYaw = kameraYaw();
            blickPitch = kameraPitch();
            eigenerBlick = true;
        }
        altBlickYaw = blickYaw;
        altBlickPitch = blickPitch;
        blickYaw = yaw;
        blickPitch = pitch;
    }

    /** Uebergibt den Blick wieder an die Maus, ohne dass das Bild springt. */
    private static void blickFreigeben() {
        if (!eigenerBlick)
            return;
        LocalPlayer spieler = Minecraft.getInstance().player;
        if (spieler != null) {
            spieler.setYRot(blickYaw);
            spieler.setXRot(blickPitch);
            spieler.yRotO = blickYaw;
            spieler.xRotO = blickPitch;
        }
        eigenerBlick = false;
    }

    public static void punktSetzen() {
        if (!aktiv() || Kamerafahrt.laeuft())
            return;
        boolean ok = Kamerafahrt.hinzufuegen(
            new Kamerafahrt.Punkt(kamera.position(), kameraYaw(), kameraPitch(), zoom));
        Minecraft.getInstance().player.displayClientMessage(ok
            ? Component.translatable("meldung.zuglichter.punkt", Kamerafahrt.anzahl())
            : Component.translatable("meldung.zuglichter.punkte_voll"), true);
    }

    public static void fahrt() {
        if (!aktiv())
            return;
        if (Kamerafahrt.laeuft()) {
            Kamerafahrt.anhalten();
            blickFreigeben();
            melden("meldung.zuglichter.fahrt_stopp");
            return;
        }
        Kamerafahrt.Punkt start = Kamerafahrt.starten();
        if (start == null) {
            melden("meldung.zuglichter.zu_wenig_punkte");
            return;
        }
        ziel = null;
        blickZiel = null;
        schwung = Vec3.ZERO;
        kamera.setPos(start.ort().x, start.ort().y, start.ort().z);
        merken();
        blickSetzen(start.yaw(), start.pitch());
        altBlickYaw = blickYaw;
        altBlickPitch = blickPitch;
        zoom = start.zoom();
    }

    public static void punkteLoeschen() {
        if (!aktiv())
            return;
        Kamerafahrt.leeren();
        if (blickZiel == null)
            blickFreigeben();
        melden("meldung.zuglichter.punkte_geloescht");
    }

    public static void anvisieren() {
        if (!aktiv())
            return;
        if (blickZiel != null) {
            blickZiel = null;
            blickFreigeben();
            melden("meldung.zuglichter.zielen_aus");
            return;
        }
        blickZiel = naechsterZug();
        if (blickZiel == null) {
            melden("meldung.zuglichter.nichts_zu_verfolgen");
            return;
        }
        Kamerafahrt.anhalten();
        melden("meldung.zuglichter.zielen_an");
    }

    private static AbstractContraptionEntity naechsterZug() {
        Vec3 ort = kamera.position();
        return Minecraft.getInstance().level
            .getEntitiesOfClass(AbstractContraptionEntity.class, kamera.getBoundingBox().inflate(96))
            .stream()
            .min(Comparator.comparingDouble(e -> e.position().distanceToSqr(ort)))
            .orElse(null);
    }

    private static void mausrad(InputEvent.MouseScrollingEvent event) {
        if (!aktiv() || event.getScrollDeltaY() == 0)
            return;
        double faktor = event.getScrollDeltaY() > 0 ? 1.2 : 1 / 1.2;
        if (Minecraft.getInstance().options.keySprint.isDown())
            zoom = Mth.clamp(zoom * faktor, 0.5, 10.0);
        else
            tempo = Mth.clamp(tempo * faktor, 0.02, 4.0);
        event.setCanceled(true);
    }

    /** Alte Position merken, damit die Bewegung zwischen zwei Ticks fluessig ist. */
    private static void merken() {
        kamera.xo = kamera.xOld = kamera.getX();
        kamera.yo = kamera.yOld = kamera.getY();
        kamera.zo = kamera.zOld = kamera.getZ();
    }

    private static int achse(KeyMapping plus, KeyMapping minus) {
        return (KameraTasten.gedrueckt(plus) ? 1 : 0) - (KameraTasten.gedrueckt(minus) ? 1 : 0);
    }

    private static void tick() {
        if (!aktiv())
            return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level != kamera.level() || !mc.player.isAlive()
            || mc.player.hurtTime > 0 || !erlaubt(mc)) {
            beenden();
            return;
        }
        if (mc.isPaused())
            return;

        Options o = mc.options;
        double vor = achse(KameraTasten.VOR, KameraTasten.ZURUECK);
        double seit = achse(KameraTasten.RECHTS, KameraTasten.LINKS);
        double hoch = achse(KameraTasten.HOCH, KameraTasten.RUNTER);

        double winkel = Math.toRadians(kameraYaw());
        Vec3 vorn = new Vec3(-Math.sin(winkel), 0, Math.cos(winkel));
        Vec3 rechts = new Vec3(-vorn.z, 0, vorn.x);
        Vec3 wunsch = vorn.scale(vor).add(rechts.scale(seit)).add(0, hoch, 0);
        if (wunsch.lengthSqr() > 1)
            wunsch = wunsch.normalize();
        wunsch = wunsch.scale(tempo * (o.keySprint.isDown() ? 3 : 1));
        schwung = weich ? schwung.scale(0.88).add(wunsch.scale(0.12)) : wunsch;

        if (Kamerafahrt.laeuft() && wunsch.lengthSqr() > 0) {
            // Wer selbst steuert, bricht die Fahrt ab.
            Kamerafahrt.anhalten();
            blickFreigeben();
        }

        merken();
        Vec3 neu;
        if (Kamerafahrt.laeuft()) {
            Kamerafahrt.Punkt punkt = Kamerafahrt.weiter(tempo);
            neu = punkt.ort();
            zoom = punkt.zoom();
            blickSetzen(blickYaw + Mth.wrapDegrees(punkt.yaw() - blickYaw), punkt.pitch());
        } else if (ziel != null && ziel.isAlive()) {
            abstand = abstand.add(schwung);
            neu = ziel.position().add(abstand);
        } else {
            ziel = null;
            neu = kamera.position().add(schwung);
        }
        kamera.setPos(neu.x, neu.y, neu.z);
        kamera.yRotO = kamera.getYRot();
        kamera.xRotO = kamera.getXRot();
        if (blickZiel != null) {
            if (blickZiel.isAlive()) {
                Vec3 hin = blickZiel.getBoundingBox().getCenter().subtract(neu);
                float yaw = (float) Math.toDegrees(Math.atan2(-hin.x, hin.z));
                float pitch = (float) -Math.toDegrees(Math.atan2(hin.y, Math.hypot(hin.x, hin.z)));
                float jetzt = kameraYaw();
                blickSetzen(jetzt + Mth.wrapDegrees(yaw - jetzt), pitch);
            } else {
                blickZiel = null;
                blickFreigeben();
            }
        } else if (eigenerBlick && !Kamerafahrt.laeuft()) {
            // Nach der Fahrt: letzter Schritt wurde schon gezeigt
            if (altBlickYaw == blickYaw && altBlickPitch == blickPitch)
                blickFreigeben();
            else
                blickSetzen(blickYaw, blickPitch);
        }
        kamera.setYRot(kameraYaw());
        kamera.setXRot(kameraPitch());
        if (o.getCameraType() != CameraType.FIRST_PERSON)
            o.setCameraType(CameraType.FIRST_PERSON);
    }
}
