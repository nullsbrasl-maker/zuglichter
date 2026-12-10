package de.pau.schienenwelt.zug;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseRailBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.RailShape;
import net.minecraft.world.phys.Vec3;

/**
 * Ein Punkt auf normalen Minecraft-Schienen: Block, Kante, von der man hereinkam, und die
 * zurueckgelegte Strecke im Block. "Vorwaerts" heisst immer: weg von der Eingangskante.
 */
public final class Gleisweg {
    /** Hoehe der Schienenoberkante ueber dem Block-Boden. */
    public static final double SCHIENE = 1 / 16.0;

    public BlockPos pos;
    public Direction von;
    public double t;
    /** Wurde bei der letzten Bewegung angehalten (Gleisende, Weiche falsch, Schiene weg). */
    public boolean blockiert;

    public Gleisweg(BlockPos pos, Direction von, double t) {
        this.pos = pos;
        this.von = von;
        this.t = t;
    }

    public Gleisweg kopie() {
        return new Gleisweg(pos, von, t);
    }

    // ------------------------------------------------------------------ Form der Schiene

    public static RailShape form(BlockGetter welt, BlockPos pos) {
        BlockState zustand = welt.getBlockState(pos);
        if (zustand.getBlock() instanceof BaseRailBlock schiene)
            return zustand.getValue(schiene.getShapeProperty());
        return null;
    }

    public static Direction[] kanten(RailShape f) {
        return switch (f) {
            case NORTH_SOUTH, ASCENDING_NORTH, ASCENDING_SOUTH -> new Direction[] {Direction.NORTH, Direction.SOUTH};
            case EAST_WEST, ASCENDING_EAST, ASCENDING_WEST -> new Direction[] {Direction.WEST, Direction.EAST};
            case SOUTH_EAST -> new Direction[] {Direction.SOUTH, Direction.EAST};
            case SOUTH_WEST -> new Direction[] {Direction.SOUTH, Direction.WEST};
            case NORTH_WEST -> new Direction[] {Direction.NORTH, Direction.WEST};
            case NORTH_EAST -> new Direction[] {Direction.NORTH, Direction.EAST};
        };
    }

    public static boolean hatKante(RailShape f, Direction kante) {
        Direction[] k = kanten(f);
        return k[0] == kante || k[1] == kante;
    }

    public static Direction andere(RailShape f, Direction kante) {
        Direction[] k = kanten(f);
        return k[0] == kante ? k[1] : k[0];
    }

    /** Liegt diese Kante einen Block hoeher (obere Seite einer Rampe)? */
    public static boolean hoch(RailShape f, Direction kante) {
        return switch (f) {
            case ASCENDING_EAST -> kante == Direction.EAST;
            case ASCENDING_WEST -> kante == Direction.WEST;
            case ASCENDING_NORTH -> kante == Direction.NORTH;
            case ASCENDING_SOUTH -> kante == Direction.SOUTH;
            default -> false;
        };
    }

    public static boolean kurve(RailShape f) {
        return switch (f) {
            case SOUTH_EAST, SOUTH_WEST, NORTH_WEST, NORTH_EAST -> true;
            default -> false;
        };
    }

    public static boolean rampe(RailShape f) {
        return f.isAscending();
    }

    public static double laenge(RailShape f) {
        if (kurve(f))
            return Math.PI / 4;
        return rampe(f) ? Math.sqrt(2) : 1.0;
    }

    private static double kx(Direction d) {
        return switch (d) {
            case WEST -> 0;
            case EAST -> 1;
            default -> 0.5;
        };
    }

    private static double kz(Direction d) {
        return switch (d) {
            case NORTH -> 0;
            case SOUTH -> 1;
            default -> 0.5;
        };
    }

    // ------------------------------------------------------------------ Bewegung

    /** Dreht die Blickrichtung um, ohne den Punkt zu verschieben. */
    public void umdrehen(BlockGetter welt) {
        RailShape f = form(welt, pos);
        if (f == null)
            return;
        if (!hatKante(f, von))
            von = kanten(f)[0];
        von = andere(f, von);
        t = laenge(f) - t;
    }

    /**
     * Bewegt den Punkt um d Bloecke (negativ = rueckwaerts). Gibt die wirklich gefahrene Strecke zurueck.
     */
    public double gehe(BlockGetter welt, double d) {
        blockiert = false;
        if (d < 0) {
            umdrehen(welt);
            double r = gehe(welt, -d);
            umdrehen(welt);
            return -r;
        }
        RailShape f = form(welt, pos);
        if (f == null) {
            blockiert = true;
            return 0;
        }
        if (!hatKante(f, von)) {
            von = kanten(f)[0];
            t = Math.min(t, laenge(f));
        }
        double rest = d;
        double gefahren = 0;
        for (int i = 0; i < 8192; i++) {
            double l = laenge(f);
            if (t + rest <= l) {
                t += rest;
                return gefahren + rest;
            }
            double schritt = l - t;
            gefahren += schritt;
            rest -= schritt;
            Direction aus = andere(f, von);
            int hy = pos.getY() + (hoch(f, aus) ? 1 : 0);
            BlockPos nachbar = new BlockPos(pos.getX() + aus.getStepX(), hy, pos.getZ() + aus.getStepZ());
            Direction ein = aus.getOpposite();
            BlockPos weiter = null;
            RailShape nf = form(welt, nachbar);
            if (nf != null && hatKante(nf, ein) && !hoch(nf, ein)) {
                weiter = nachbar;
            } else {
                BlockPos unten = nachbar.below();
                RailShape uf = form(welt, unten);
                if (uf != null && hatKante(uf, ein) && hoch(uf, ein)) {
                    weiter = unten;
                    nf = uf;
                }
            }
            if (weiter == null) {
                t = l;
                blockiert = true;
                return gefahren;
            }
            pos = weiter;
            von = ein;
            t = 0;
            f = nf;
        }
        return gefahren;
    }

    // ------------------------------------------------------------------ Lage

    /** Weltpunkt auf der Schienenoberkante. */
    public Vec3 punkt(BlockGetter welt) {
        RailShape f = form(welt, pos);
        if (f == null)
            return new Vec3(pos.getX() + 0.5, pos.getY() + SCHIENE, pos.getZ() + 0.5);
        Direction a = hatKante(f, von) ? von : kanten(f)[0];
        Direction b = andere(f, a);
        double l = laenge(f);
        double u = Math.max(0, Math.min(1, t / l));
        double lx, lz;
        if (kurve(f)) {
            // Viertelkreis um die gemeinsame Ecke der beiden Kanten
            double cx = a.getAxis() == Direction.Axis.X ? kx(a) : kx(b);
            double cz = a.getAxis() == Direction.Axis.Z ? kz(a) : kz(b);
            double wa = Math.atan2(kz(a) - cz, kx(a) - cx);
            double wb = Math.atan2(kz(b) - cz, kx(b) - cx);
            double dw = wb - wa;
            while (dw > Math.PI) dw -= 2 * Math.PI;
            while (dw < -Math.PI) dw += 2 * Math.PI;
            double w = wa + dw * u;
            lx = cx + 0.5 * Math.cos(w);
            lz = cz + 0.5 * Math.sin(w);
        } else {
            lx = kx(a) + (kx(b) - kx(a)) * u;
            lz = kz(a) + (kz(b) - kz(a)) * u;
        }
        double ha = hoch(f, a) ? 1 : 0;
        double hb = hoch(f, b) ? 1 : 0;
        double ly = ha + (hb - ha) * u;
        return new Vec3(pos.getX() + lx, pos.getY() + ly + SCHIENE, pos.getZ() + lz);
    }

    /** Fahrtrichtung (waagerecht, normiert) an dieser Stelle. */
    public Vec3 richtung(BlockGetter welt) {
        Gleisweg vor = kopie();
        double weg = vor.gehe(welt, 0.05);
        Vec3 a = punkt(welt);
        Vec3 b = vor.punkt(welt);
        Vec3 d = new Vec3(b.x - a.x, 0, b.z - a.z);
        if (weg < 0.01 || d.lengthSqr() < 1e-8) {
            Gleisweg zur = kopie();
            zur.gehe(welt, -0.05);
            Vec3 c = zur.punkt(welt);
            d = new Vec3(a.x - c.x, 0, a.z - c.z);
        }
        return d.lengthSqr() < 1e-8 ? new Vec3(0, 0, 1) : d.normalize();
    }

    public boolean aufSchiene(BlockGetter welt) {
        return form(welt, pos) != null;
    }

    /** Waehlt die Eingangskante so, dass "vorwaerts" moeglichst in die Blickrichtung zeigt. */
    public static Gleisweg ausBlick(BlockGetter welt, BlockPos pos, Vec3 blick) {
        RailShape f = form(welt, pos);
        if (f == null)
            return null;
        Direction[] k = kanten(f);
        double s0 = k[0].getStepX() * blick.x + k[0].getStepZ() * blick.z;
        double s1 = k[1].getStepX() * blick.x + k[1].getStepZ() * blick.z;
        // Ausgang ist die Kante in Blickrichtung, also kommt man von der anderen
        Direction von = s0 > s1 ? k[1] : k[0];
        return new Gleisweg(pos, von, laenge(f) / 2);
    }

    // ------------------------------------------------------------------ Speichern

    public CompoundTag speichern() {
        CompoundTag tag = new CompoundTag();
        tag.putLong("P", pos.asLong());
        tag.putInt("V", von.get3DDataValue());
        tag.putDouble("T", t);
        return tag;
    }

    public static Gleisweg laden(CompoundTag tag) {
        return new Gleisweg(BlockPos.of(tag.getLong("P")), Direction.from3DDataValue(tag.getInt("V")),
            tag.getDouble("T"));
    }
}
