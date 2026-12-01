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
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderHandEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * Freie Kamera zum Filmen. Die Spielfigur bleibt stehen oder sitzen. Die Kamera ist eine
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

    // Einstellungen, die beim Beenden wiederhergestellt werden
    private static boolean altHud;
    private static boolean altKino;
    private static CameraType altAnsicht;
    private static float altYaw;
    private static float altPitch;

    private FreieKamera() {}

    public static boolean aktiv() {
        return kamera != null;
    }

    public static void registrieren() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> beenden());
        NeoForge.EVENT_BUS.addListener(MovementInputUpdateEvent.class, e -> {
            if (!aktiv())
                return;
            var eingabe = e.getInput();
            eingabe.forwardImpulse = 0;
            eingabe.leftImpulse = 0;
            eingabe.up = false;
            eingabe.down = false;
            eingabe.left = false;
            eingabe.right = false;
            eingabe.jumping = false;
            eingabe.shiftKeyDown = false;
        });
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
                e.setYaw(spieler.getViewYRot(anteil));
                e.setPitch(spieler.getViewXRot(anteil));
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
        altYaw = mc.player.getYRot();
        altPitch = mc.player.getXRot();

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
        mc.options.hideGui = altHud;
        mc.options.smoothCamera = altKino;
        mc.options.setCameraType(altAnsicht);
        if (mc.player != null) {
            mc.player.setYRot(altYaw);
            mc.player.setXRot(altPitch);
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
        Minecraft mc = Minecraft.getInstance();
        Vec3 ort = kamera.position();
        ziel = mc.level.getEntitiesOfClass(AbstractContraptionEntity.class, kamera.getBoundingBox().inflate(64))
            .stream()
            .min(Comparator.comparingDouble(e -> e.position().distanceToSqr(ort)))
            .orElse(null);
        if (ziel == null) {
            melden("meldung.zuglichter.nichts_zu_verfolgen");
            return;
        }
        abstand = ort.subtract(ziel.position());
        melden("meldung.zuglichter.verfolgen_an");
    }

    public static void weich() {
        weich = !weich;
        if (aktiv())
            Minecraft.getInstance().options.smoothCamera = weich;
        melden(weich ? "meldung.zuglichter.weich_an" : "meldung.zuglichter.weich_aus");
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

        double winkel = Math.toRadians(mc.player.getYRot());
        Vec3 vorn = new Vec3(-Math.sin(winkel), 0, Math.cos(winkel));
        Vec3 rechts = new Vec3(-vorn.z, 0, vorn.x);
        Vec3 wunsch = vorn.scale(vor).add(rechts.scale(seit)).add(0, hoch, 0);
        if (wunsch.lengthSqr() > 1)
            wunsch = wunsch.normalize();
        wunsch = wunsch.scale(tempo * (o.keySprint.isDown() ? 3 : 1));
        schwung = weich ? schwung.scale(0.88).add(wunsch.scale(0.12)) : wunsch;

        merken();
        Vec3 neu;
        if (ziel != null && ziel.isAlive()) {
            abstand = abstand.add(schwung);
            neu = ziel.position().add(abstand);
        } else {
            ziel = null;
            neu = kamera.position().add(schwung);
        }
        kamera.setPos(neu.x, neu.y, neu.z);
        kamera.yRotO = kamera.getYRot();
        kamera.xRotO = kamera.getXRot();
        kamera.setYRot(mc.player.getYRot());
        kamera.setXRot(mc.player.getXRot());
        if (o.getCameraType() != CameraType.FIRST_PERSON)
            o.setCameraType(CameraType.FIRST_PERSON);
    }
}
