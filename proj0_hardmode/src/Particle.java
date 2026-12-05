import java.util.Map;
import java.awt.Color;
import edu.princeton.cs.algs4.StdRandom;

public class Particle {
    public static final int PLANT_LIFESPAN = 150;
    public static final int FLOWER_LIFESPAN = 75;
    public static final int FIRE_LIFESPAN = 10;
    public static final Map<ParticleFlavor, Integer> LIFESPANS =
            Map.of(ParticleFlavor.FLOWER, FLOWER_LIFESPAN,
                    ParticleFlavor.PLANT, PLANT_LIFESPAN,
                    ParticleFlavor.FIRE, FIRE_LIFESPAN);

    ParticleFlavor flavor;
    Integer lifespan;

    Particle(ParticleFlavor p)  {
        flavor = p;
        lifespan = LIFESPANS.get(flavor);
        if (lifespan == null) {
            lifespan = -1;
        }
    }

    /*
    * If the flavor is EMPTY, then return Color.BLACK.
    * If the flavor is SAND, then return Color.YELLOW.
    * If the flavor is BARRIER, then return Color.GRAY.
    * If the flavor is WATER, then return Color.BLUE.
    * If the flavor is FOUNTAIN, then return Color.CYAN.
    * If the flavor is PLANT, then return new Color(0, 255, 0). This is a color that has 0 red,
    *   255 green, and 0 blue as its three components.
    * If the flavor is FIRE, then return a color which has 255 red, 0 green, 0 blue.
    * If the flavor is FLOWER, then return a Color which has 255 red, 141 green, 161 blue.
    **/
    public Color color() {
        double ratio;
        int r, g, b;
        switch (flavor) {
            case ParticleFlavor.SAND:
                return Color.YELLOW;
            case ParticleFlavor.BARRIER:
                return Color.GRAY;
            case ParticleFlavor.WATER:
                return Color.BLUE;
            case ParticleFlavor.FOUNTAIN:
                return Color.CYAN;
            case ParticleFlavor.PLANT:
                ratio = (double) Math.clamp(lifespan, 0, PLANT_LIFESPAN) / PLANT_LIFESPAN;
                g = 120 + (int) Math.round((255 - 120) * ratio);
                return new Color(0, g, 0);
            case ParticleFlavor.FIRE:
                ratio = (double) Math.clamp(lifespan, 0, FIRE_LIFESPAN) / FIRE_LIFESPAN;
                r = (int) Math.round(255 * ratio);
                return new Color(r, 0, 0);
            case ParticleFlavor.FLOWER:
                ratio = (double) Math.clamp(lifespan, 0, FLOWER_LIFESPAN) / FLOWER_LIFESPAN;
                r = 120 + (int) Math.round((255 - 120) * ratio);
                g = 70 + (int) Math.round((141 - 70) * ratio);
                b = 80 + (int) Math.round((161 - 80) * ratio);
                return new Color(r, g, b);
            default:
                return Color.BLACK;
        }
    }

    /*
     * other.flavor should be equal to the current particle’s flavor
     * other.lifespan should be equal to the current particle’s lifespan
     * The current particle’s flavor should be set to EMPTY (because it moved, leaving emptiness behind)
     * The current particle’s lifespan should be set to -1 (because it moved, leaving emptiness behind)
     **/
    void moveInto(Particle other) {
        other.flavor = flavor;
        other.lifespan = lifespan;
        flavor = ParticleFlavor.EMPTY;
        lifespan = -1;
    }

    /*
     * Check the neighbor in the down direction, e.g. neighbors.get(Direction.DOWN).
     * If that neighbor has a flavor equal to ParticleFlavor.EMPTY, then the current
     * particle should moveInto that particle. You’ll want to use your moveInto function
     * from earlier.
     */
    public void fall(Map<Direction, Particle> neighbors) {
        if (neighbors.get(Direction.DOWN).flavor == ParticleFlavor.EMPTY) {
            moveInto(neighbors.get(Direction.DOWN));
        }
    }

    /*
     * If the flavor of the current particle is EMPTY, return immediately.
     * If the flavor of the current particle is not BARRIER, call fall
     * If the flavor of the current particle is WATER, call flow.
     * If the flavor of the current particle is PLANT or FLOWER, call grow.
     * if the current particle is fire, then burn is called.
     */
    public void action(Map<Direction, Particle> neighbors) {
        if (flavor == ParticleFlavor.EMPTY) {
            return;
        }
        if (flavor != ParticleFlavor.BARRIER) {
            fall(neighbors);
        }
        if (flavor == ParticleFlavor.WATER) {
            flow(neighbors);
        }
        if (flavor == ParticleFlavor.PLANT || flavor == ParticleFlavor.FLOWER) {
            grow(neighbors);
        }
        if (flavor == ParticleFlavor.FIRE) {
            burn(neighbors);
        }
    }

    /*
     * With 1/3 chance, don’t do anything.
     * With 1/3 chance, if the left neighbor is empty, moveInto it.
     *With 1/3 chance, if the right neighbor is empty, moveInto it.
     */
    public void flow(Map<Direction, Particle> neighbors) {
        int ran = StdRandom.uniformInt(3);
        if (ran == 1) {
            if (neighbors.get(Direction.LEFT).flavor == ParticleFlavor.EMPTY) {
                moveInto(neighbors.get(Direction.LEFT));
            }
        }
        if (ran == 2) {
            if (neighbors.get(Direction.RIGHT).flavor == ParticleFlavor.EMPTY) {
                moveInto(neighbors.get(Direction.RIGHT));
            }
        }
    }

    /*
     * With 10% chance, if the UP neighbor is empty, set the flavor of the up neighbor
     *   to the same flavor as the current particle.
     * With 10% chance, if the LEFT neighbor is empty, set the flavor of the left neighbor
     *   to the same flavor as the current particle.
     * With 10% chance, if the RIGHT neighbor is empty, set the flavor of the right neighbor
     *   to the same flavor as the current particle.
     * With 70% chance do none of the above.
     */
    public void grow(Map<Direction, Particle> neighbors) {
        int ran = StdRandom.uniformInt(10);
        if (ran == 0) {
            if (neighbors.get(Direction.UP).flavor == ParticleFlavor.EMPTY) {
                neighbors.get(Direction.UP).flavor = flavor;
                neighbors.get(Direction.UP).lifespan = LIFESPANS.getOrDefault(flavor, -1);
            }
        }
        if (ran == 1) {
            if (neighbors.get(Direction.LEFT).flavor == ParticleFlavor.EMPTY) {
                neighbors.get(Direction.LEFT).flavor = flavor;
                neighbors.get(Direction.LEFT).lifespan = LIFESPANS.getOrDefault(flavor, -1);
            }
        }
        if (ran == 2) {
            if (neighbors.get(Direction.RIGHT).flavor == ParticleFlavor.EMPTY) {
                neighbors.get(Direction.RIGHT).flavor = flavor;
                neighbors.get(Direction.RIGHT).lifespan = LIFESPANS.getOrDefault(flavor, -1);
            }
        }
    }

    /*
     * If the lifespan of the current particle is greater than 0, subtract 1 from the lifespan.
     * If the lifespan of the current particle is zero, set its flavor to EMPTY and its
     *  lifespan to -1.
     */
    public void decrementLifespan() {
        if (lifespan > 0) {
            lifespan--;
        }
        if (lifespan == 0) {
            flavor = ParticleFlavor.EMPTY;
            lifespan = -1;
        }
    }

    /*
     * If any neighbor is either PLANT or FLOWER, with 40% chance independently, set that
     * neighbor’s flavor to ParticleFlavor.FIRE and set its lifespan to FIRE_LIFESPAN.
     */
    public void burn(Map<Direction, Particle> neighbors) {
        for (Particle p : neighbors.values()) {
            if (p.flavor == ParticleFlavor.PLANT || p.flavor == ParticleFlavor.FLOWER) {
                int ran = StdRandom.uniformInt(10);
                if (ran < 4) {
                    p.flavor = ParticleFlavor.FIRE;
                    p.lifespan = FIRE_LIFESPAN;
                }
            }
        }
    }

}
