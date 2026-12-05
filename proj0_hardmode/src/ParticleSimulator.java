import edu.princeton.cs.algs4.StdDraw;

import java.util.HashMap;
import java.util.Map;

public class ParticleSimulator {
    public static final Map<Character, ParticleFlavor> LETTER_TO_PARTICLE = Map.of(
            's', ParticleFlavor.SAND,
            'b', ParticleFlavor.BARRIER,
            'w', ParticleFlavor.WATER,
            'p', ParticleFlavor.PLANT,
            'f', ParticleFlavor.FIRE,
            '.', ParticleFlavor.EMPTY,
            'n', ParticleFlavor.FOUNTAIN,
            'z', ParticleFlavor.FLOWER
    );

    public Particle[][] particles;
    public int width;
    public int height;

    ParticleSimulator(int w, int h) {
        width = w;
        height = h;
        particles = new Particle[width][height];
        for (int i = 0; i < width; ++i) {
            for (int k = 0; k < height; ++k) {
                particles[i][k] = new Particle(ParticleFlavor.EMPTY);
            }
        }
    }

    public void drawParticles() {
        for (int x = 0; x < width; x += 1) {
            for (int y = 0; y < height; y += 1) {
                StdDraw.setPenColor(particles[x][y].color());
                StdDraw.filledSquare(x + 0.5, y + 0.5, 0.5);
            }
        }
    }

    public boolean validIndex(int x, int y) {
        return 0 <= x && x < width && 0 <= y && y < height;
    }

    public Map<Direction, Particle> getNeighbors(int x, int y) {
        Map<Direction, Particle> m = new HashMap<>();
        m.put(Direction.LEFT, new Particle(ParticleFlavor.BARRIER));
        m.put(Direction.RIGHT, new Particle(ParticleFlavor.BARRIER));
        m.put(Direction.DOWN, new Particle(ParticleFlavor.BARRIER));
        m.put(Direction.UP, new Particle(ParticleFlavor.BARRIER));
        if (width > 1) {
            if (x != width - 1) {
                m.put(Direction.RIGHT, particles[x + 1][y]);
            }
            if (x != 0) {
                m.put(Direction.LEFT, particles[x - 1] [y]);
            }
        }
        if (height > 1) {
            if (y != height - 1) {
                m.put(Direction.UP, particles[x][y + 1]);
            }
            if (y != 0) {
                m.put(Direction.DOWN, particles[x][y - 1]);
            }
        }
        return m;
    }

    /*
     * It should call fall on every particle in the grid.
     */
    public void tick() {
        for (int i = 0; i < width; ++i) {
            for (int k = 0; k < height; ++k) {
                Map<Direction, Particle> m = getNeighbors(i, k);
                particles[i][k].action(m);
                particles[i][k].decrementLifespan();
            }
        }
    }

    @Override
    public String toString() {
        // 1. Build a reverse map to look up characters by Flavor
        Map<ParticleFlavor, Character> flavorToChar = new HashMap<>();
        for (Map.Entry<Character, ParticleFlavor> entry : LETTER_TO_PARTICLE.entrySet()) {
            flavorToChar.put(entry.getValue(), entry.getKey());
        }

        StringBuilder sb = new StringBuilder();

        // Have to iterate from the top so that
        // the top particles are shown first.
        for (int y = height - 1; y >= 0; y -= 1) {
            for (int x = 0; x < width; x += 1) {
                Particle p = particles[x][y];
                sb.append(flavorToChar.get(p.flavor));
            }
            sb.append("\n");
        }
        return sb.toString();
    }


    static void main() {
        ParticleSimulator particleSimulator = new ParticleSimulator(150, 150);
        StdDraw.setXscale(0, particleSimulator.width);
        StdDraw.setYscale(0, particleSimulator.height);
        StdDraw.enableDoubleBuffering();
        StdDraw.clear(StdDraw.BLACK);
        ParticleFlavor nextParticleFlavor = ParticleFlavor.SAND;

        while (true) {
            if (StdDraw.hasNextKeyTyped()) {
                nextParticleFlavor = LETTER_TO_PARTICLE.get(StdDraw.nextKeyTyped());
            }

            if (StdDraw.isMousePressed()) {
                int x = (int) StdDraw.mouseX();
                int y = (int) StdDraw.mouseY();
                if (particleSimulator.validIndex(x, y)) {
                    particleSimulator.particles[x][y] = new Particle(nextParticleFlavor);
                }
            }

            particleSimulator.tick();
            particleSimulator.drawParticles();
            StdDraw.show();
            StdDraw.pause(5);
        }
    }

}
