import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.MethodOrderer;
import org.junit.jupiter.api.Order;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestMethodOrder;
import org.junit.jupiter.api.Timeout;

import java.awt.Color;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static com.google.common.truth.Truth.assertThat;
import static com.google.common.truth.Truth.assertWithMessage;
import static org.junit.jupiter.api.Assertions.fail;

/**
 * Local Gradescope-style autograder for Project 0 Hard Mode.
 *
 * <p>Run {@link #main}. Each test is worth the {@link Points} on it and scores
 * all or nothing. Random rules must land inside a 5-standard-deviation window:
 * a spec-correct implementation stays inside, and a wrong probability does not.
 *
 * <p>Spec: https://fa26.datastructur.es/projects/proj0_hardmode/
 */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class MyGradeTest {

    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    @interface Points {
        int value();
    }

    private static final int RATE_Z = 5;

    public static void main(String[] args) {
        List<Method> tests = new ArrayList<>();
        for (Method method : MyGradeTest.class.getDeclaredMethods()) {
            if (method.getAnnotation(Test.class) != null) {
                tests.add(method);
            }
        }
        tests.sort(Comparator.comparingInt(method -> {
            Order order = method.getAnnotation(Order.class);
            return order == null ? Integer.MAX_VALUE : order.value();
        }));

        int table = 0;
        for (Method method : tests) {
            Points points = method.getAnnotation(Points.class);
            if (points == null) {
                throw new IllegalStateException(method.getName() + " is missing @Points");
            }
            table += points.value();
        }
        if (table != 100) {
            throw new IllegalStateException("Point table sums to " + table + ", expected 100");
        }

        System.out.println("mygradetest  —  Project 0 Hard Mode");
        System.out.println("All-or-nothing tests, 100 points. Random cases use a 5-SD window.");
        System.out.println("------------------------------------------------------------------");

        int earned = 0;
        int passed = 0;
        for (Method method : tests) {
            int points = method.getAnnotation(Points.class).value();
            DisplayName displayName = method.getAnnotation(DisplayName.class);
            String label = displayName == null ? method.getName() : displayName.value();
            try {
                method.invoke(new MyGradeTest());
                earned += points;
                passed++;
                System.out.printf(" PASS  %2d/%-2d  %s%n", points, points, label);
            } catch (InvocationTargetException wrapped) {
                System.out.printf(" FAIL   0/%-2d  %s%n", points, label);
                printFailure(wrapped.getCause());
            } catch (ReflectiveOperationException e) {
                System.out.printf(" FAIL   0/%-2d  %s%n", points, label);
                printFailure(e);
            }
        }

        System.out.println("------------------------------------------------------------------");
        System.out.printf("Tests passed: %d / %d%n", passed, tests.size());
        System.out.printf("SCORE: %d / 100%n", earned);
        if (earned != 100) {
            System.exit(1);
        }
    }

    private static void printFailure(Throwable cause) {
        if (cause == null) {
            System.out.println("        (no exception)");
            return;
        }
        String message = cause.getMessage();
        if (message == null || message.isBlank()) {
            message = cause.toString();
        }
        String[] lines = message.strip().split("\\R");
        int limit = Math.min(lines.length, 24);
        for (int i = 0; i < limit; i++) {
            System.out.println("        " + lines[i]);
        }
        if (lines.length > limit) {
            System.out.println("        ...");
        }
        if (!(cause instanceof AssertionError)) {
            StackTraceElement[] trace = cause.getStackTrace();
            int frames = Math.min(trace.length, 6);
            for (int i = 0; i < frames; i++) {
                System.out.println("        at " + trace[i]);
            }
        }
    }

    @Test
    @Order(1)
    @Points(5)
    @DisplayName("Constructor flavors and lifespans (5 pts)")
    public void constructorFlavorsAndLifespans() {
        assertThat(Particle.PLANT_LIFESPAN).isEqualTo(150);
        assertThat(Particle.FLOWER_LIFESPAN).isEqualTo(75);
        assertThat(Particle.FIRE_LIFESPAN).isEqualTo(10);
        assertThat(Particle.LIFESPANS).containsExactly(
                ParticleFlavor.FLOWER, Particle.FLOWER_LIFESPAN,
                ParticleFlavor.PLANT, Particle.PLANT_LIFESPAN,
                ParticleFlavor.FIRE, Particle.FIRE_LIFESPAN);

        Map<ParticleFlavor, Integer> expected = Map.of(
                ParticleFlavor.EMPTY, -1,
                ParticleFlavor.SAND, -1,
                ParticleFlavor.BARRIER, -1,
                ParticleFlavor.WATER, -1,
                ParticleFlavor.FOUNTAIN, -1,
                ParticleFlavor.PLANT, Particle.PLANT_LIFESPAN,
                ParticleFlavor.FLOWER, Particle.FLOWER_LIFESPAN,
                ParticleFlavor.FIRE, Particle.FIRE_LIFESPAN);
        for (ParticleFlavor flavor : ParticleFlavor.values()) {
            Particle first = new Particle(flavor);
            Particle second = new Particle(flavor);
            assertWithMessage("new Particle(%s) flavor", flavor)
                    .that(first.flavor).isEqualTo(flavor);
            assertWithMessage("new Particle(%s) lifespan", flavor)
                    .that(first.lifespan).isEqualTo(expected.get(flavor));
            assertWithMessage("two %s particles must be different objects", flavor)
                    .that(first).isNotSameInstanceAs(second);
            first.lifespan = 12345;
            assertWithMessage("mutating one %s must not change another", flavor)
                    .that(second.lifespan).isEqualTo(expected.get(flavor));
        }
    }

    @Test
    @Order(2)
    @Points(4)
    @DisplayName("Base particle colors (4 pts)")
    public void baseColors() {
        assertThat(new Particle(ParticleFlavor.EMPTY).color()).isEqualTo(Color.BLACK);
        assertThat(new Particle(ParticleFlavor.SAND).color()).isEqualTo(Color.YELLOW);
        assertThat(new Particle(ParticleFlavor.BARRIER).color()).isEqualTo(Color.GRAY);
        assertThat(new Particle(ParticleFlavor.WATER).color()).isEqualTo(Color.BLUE);
        assertThat(new Particle(ParticleFlavor.FOUNTAIN).color()).isEqualTo(Color.CYAN);
        assertThat(new Particle(ParticleFlavor.PLANT).color()).isEqualTo(new Color(0, 255, 0));
        assertThat(new Particle(ParticleFlavor.FIRE).color()).isEqualTo(new Color(255, 0, 0));
        assertThat(new Particle(ParticleFlavor.FLOWER).color()).isEqualTo(new Color(255, 141, 161));
    }

    @Test
    @Order(3)
    @Points(5)
    @DisplayName("Lifespan-scaled plant, flower, and fire colors (5 pts)")
    public void agedColors() {
        int[] plantLives = {0, 1, Particle.PLANT_LIFESPAN / 2, Particle.PLANT_LIFESPAN,
                Particle.PLANT_LIFESPAN + 40, -8};
        for (int lifespan : plantLives) {
            assertColor(ParticleFlavor.PLANT, lifespan, plantColor(lifespan));
        }
        int[] flowerLives = {0, 1, Particle.FLOWER_LIFESPAN / 2, Particle.FLOWER_LIFESPAN,
                Particle.FLOWER_LIFESPAN + 10, -3};
        for (int lifespan : flowerLives) {
            assertColor(ParticleFlavor.FLOWER, lifespan, flowerColor(lifespan));
        }
        int[] fireLives = {0, 1, Particle.FIRE_LIFESPAN / 2, Particle.FIRE_LIFESPAN,
                Particle.FIRE_LIFESPAN + 5, -1};
        for (int lifespan : fireLives) {
            assertColor(ParticleFlavor.FIRE, lifespan, fireColor(lifespan));
        }

        for (ParticleFlavor flavor : List.of(ParticleFlavor.EMPTY, ParticleFlavor.SAND,
                ParticleFlavor.BARRIER, ParticleFlavor.WATER, ParticleFlavor.FOUNTAIN)) {
            Color fresh = new Particle(flavor).color();
            for (int lifespan : new int[] {0, 40, -2}) {
                Particle particle = new Particle(flavor);
                particle.lifespan = lifespan;
                assertWithMessage("%s color ignores lifespan %s", flavor, lifespan)
                        .that(particle.color()).isEqualTo(fresh);
            }
        }
    }

    @Test
    @Order(4)
    @Points(5)
    @DisplayName("moveInto copies flavor and lifespan (5 pts)")
    public void moveIntoCopiesFlavorAndLifespan() {
        for (ParticleFlavor flavor : ParticleFlavor.values()) {
            for (int lifespan : new int[] {-1, 0, 1, 8}) {
                Particle source = new Particle(flavor);
                source.lifespan = lifespan;
                Particle destination = new Particle(ParticleFlavor.WATER);
                destination.lifespan = 99;
                source.moveInto(destination);

                assertWithMessage("destination flavor after %s lifespan %s moves in", flavor, lifespan)
                        .that(destination.flavor).isEqualTo(flavor);
                assertWithMessage("destination lifespan after %s lifespan %s moves in", flavor, lifespan)
                        .that(destination.lifespan).isEqualTo(lifespan);
                assertWithMessage("source flavor after moving")
                        .that(source.flavor).isEqualTo(ParticleFlavor.EMPTY);
                assertWithMessage("source lifespan after moving")
                        .that(source.lifespan).isEqualTo(-1);
            }
        }
    }

    @Test
    @Order(5)
    @Points(5)
    @DisplayName("Simulator grid is sized, empty, and unshared (5 pts)")
    public void simulatorConstructor() {
        assertEmptyGrid(1, 1);
        assertEmptyGrid(4, 7);
        assertEmptyGrid(7, 4);
        assertEmptyGrid(20, 30);
    }

    @Test
    @Order(6)
    @Points(3)
    @DisplayName("Letter map and toString (3 pts)")
    public void letterMapAndToString() {
        assertThat(ParticleSimulator.LETTER_TO_PARTICLE).containsExactly(
                's', ParticleFlavor.SAND,
                'b', ParticleFlavor.BARRIER,
                'w', ParticleFlavor.WATER,
                'p', ParticleFlavor.PLANT,
                'f', ParticleFlavor.FIRE,
                '.', ParticleFlavor.EMPTY,
                'n', ParticleFlavor.FOUNTAIN,
                'z', ParticleFlavor.FLOWER);

        ParticleSimulator sim = new ParticleSimulator(4, 2);
        sim.particles[0][1] = new Particle(ParticleFlavor.SAND);
        sim.particles[1][1] = new Particle(ParticleFlavor.FLOWER);
        sim.particles[2][1] = new Particle(ParticleFlavor.FOUNTAIN);
        sim.particles[3][1] = new Particle(ParticleFlavor.FIRE);
        sim.particles[0][0] = new Particle(ParticleFlavor.WATER);
        sim.particles[1][0] = new Particle(ParticleFlavor.BARRIER);
        sim.particles[2][0] = new Particle(ParticleFlavor.EMPTY);
        sim.particles[3][0] = new Particle(ParticleFlavor.PLANT);

        assertWithMessage("toString is top row first, x left to right, newline after every row")
                .that(sim.toString())
                .isEqualTo("sznf\nwb.p\n");
    }

    @Test
    @Order(7)
    @Points(4)
    @DisplayName("validIndex boundaries (4 pts)")
    public void validIndexBoundaries() {
        ParticleSimulator sim = new ParticleSimulator(10, 20);
        assertThat(sim.validIndex(0, 0)).isTrue();
        assertThat(sim.validIndex(9, 19)).isTrue();
        assertThat(sim.validIndex(0, 19)).isTrue();
        assertThat(sim.validIndex(9, 0)).isTrue();
        assertThat(sim.validIndex(5, 10)).isTrue();
        assertThat(sim.validIndex(-1, 0)).isFalse();
        assertThat(sim.validIndex(0, -1)).isFalse();
        assertThat(sim.validIndex(-1, -1)).isFalse();
        assertThat(sim.validIndex(10, 0)).isFalse();
        assertThat(sim.validIndex(9, 20)).isFalse();
        assertThat(sim.validIndex(10, 20)).isFalse();
        assertThat(sim.validIndex(10, 19)).isFalse();
        assertThat(sim.validIndex(100, 100)).isFalse();
        assertThat(sim.validIndex(Integer.MIN_VALUE, 0)).isFalse();
        assertThat(sim.validIndex(0, Integer.MAX_VALUE)).isFalse();

        ParticleSimulator one = new ParticleSimulator(1, 1);
        assertThat(one.validIndex(0, 0)).isTrue();
        assertThat(one.validIndex(1, 0)).isFalse();
        assertThat(one.validIndex(0, 1)).isFalse();
        assertThat(one.validIndex(-1, 0)).isFalse();
    }

    @Test
    @Order(8)
    @Points(8)
    @DisplayName("getNeighbors references and edges (8 pts)")
    public void getNeighborsReferencesAndEdges() {
        ParticleSimulator sim = new ParticleSimulator(3, 3);
        sim.particles[1][2] = new Particle(ParticleFlavor.WATER);
        sim.particles[1][0] = new Particle(ParticleFlavor.SAND);
        sim.particles[0][1] = new Particle(ParticleFlavor.FIRE);
        sim.particles[2][1] = new Particle(ParticleFlavor.PLANT);
        sim.particles[0][0] = new Particle(ParticleFlavor.BARRIER);
        sim.particles[2][2] = new Particle(ParticleFlavor.FLOWER);

        Map<Direction, Particle> center = sim.getNeighbors(1, 1);
        assertNeighborMap(center);
        assertWithMessage("center UP is the grid cell, not a copy")
                .that(center.get(Direction.UP)).isSameInstanceAs(sim.particles[1][2]);
        assertWithMessage("center DOWN is the grid cell, not a copy")
                .that(center.get(Direction.DOWN)).isSameInstanceAs(sim.particles[1][0]);
        assertWithMessage("center LEFT is the grid cell, not a copy")
                .that(center.get(Direction.LEFT)).isSameInstanceAs(sim.particles[0][1]);
        assertWithMessage("center RIGHT is the grid cell, not a copy")
                .that(center.get(Direction.RIGHT)).isSameInstanceAs(sim.particles[2][1]);

        center.get(Direction.UP).flavor = ParticleFlavor.FOUNTAIN;
        assertWithMessage("mutating a returned neighbor must mutate the grid")
                .that(sim.particles[1][2].flavor).isEqualTo(ParticleFlavor.FOUNTAIN);
        sim.particles[1][2].flavor = ParticleFlavor.WATER;

        assertCorner(sim, 0, 0, Direction.UP, Direction.RIGHT);
        assertCorner(sim, 2, 0, Direction.UP, Direction.LEFT);
        assertCorner(sim, 0, 2, Direction.DOWN, Direction.RIGHT);
        assertCorner(sim, 2, 2, Direction.DOWN, Direction.LEFT);

        Map<Direction, Particle> top = sim.getNeighbors(1, 2);
        assertOffGrid(sim, top.get(Direction.UP));
        assertThat(top.get(Direction.DOWN)).isSameInstanceAs(sim.particles[1][1]);
        assertThat(top.get(Direction.LEFT)).isSameInstanceAs(sim.particles[0][2]);
        assertThat(top.get(Direction.RIGHT)).isSameInstanceAs(sim.particles[2][2]);

        ParticleSimulator column = new ParticleSimulator(1, 5);
        column.particles[0][2] = new Particle(ParticleFlavor.SAND);
        column.particles[0][3] = new Particle(ParticleFlavor.WATER);
        column.particles[0][1] = new Particle(ParticleFlavor.FIRE);
        Map<Direction, Particle> midColumn = column.getNeighbors(0, 2);
        assertThat(midColumn.get(Direction.UP)).isSameInstanceAs(column.particles[0][3]);
        assertThat(midColumn.get(Direction.DOWN)).isSameInstanceAs(column.particles[0][1]);
        assertOffGrid(column, midColumn.get(Direction.LEFT));
        assertOffGrid(column, midColumn.get(Direction.RIGHT));

        ParticleSimulator row = new ParticleSimulator(5, 1);
        row.particles[2][0] = new Particle(ParticleFlavor.PLANT);
        row.particles[1][0] = new Particle(ParticleFlavor.SAND);
        row.particles[3][0] = new Particle(ParticleFlavor.FLOWER);
        Map<Direction, Particle> midRow = row.getNeighbors(2, 0);
        assertThat(midRow.get(Direction.LEFT)).isSameInstanceAs(row.particles[1][0]);
        assertThat(midRow.get(Direction.RIGHT)).isSameInstanceAs(row.particles[3][0]);
        assertOffGrid(row, midRow.get(Direction.UP));
        assertOffGrid(row, midRow.get(Direction.DOWN));

        ParticleSimulator single = new ParticleSimulator(1, 1);
        Map<Direction, Particle> only = single.getNeighbors(0, 0);
        assertNeighborMap(only);
        for (Direction direction : Direction.values()) {
            assertOffGrid(single, only.get(direction));
        }

        List<ParticleFlavor> before = flavors(sim);
        sim.getNeighbors(1, 1);
        assertWithMessage("getNeighbors must not change the grid")
                .that(flavors(sim)).isEqualTo(before);
    }

    @Test
    @Order(9)
    @Points(6)
    @DisplayName("fall moves only into EMPTY (6 pts)")
    public void fallMovesOnlyIntoEmpty() {
        Particle sand = new Particle(ParticleFlavor.SAND);
        sand.lifespan = 7;
        Particle below = new Particle(ParticleFlavor.EMPTY);
        Particle left = new Particle(ParticleFlavor.EMPTY);
        Particle right = new Particle(ParticleFlavor.EMPTY);
        Particle up = new Particle(ParticleFlavor.EMPTY);
        sand.fall(neighbors(below, up, left, right));
        assertWithMessage("sand should moveInto the empty cell below, keeping lifespan 7")
                .that(below.flavor).isEqualTo(ParticleFlavor.SAND);
        assertThat(below.lifespan).isEqualTo(7);
        assertThat(sand.flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(sand.lifespan).isEqualTo(-1);
        assertThat(left.flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(right.flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(up.flavor).isEqualTo(ParticleFlavor.EMPTY);

        for (ParticleFlavor blocker : List.of(ParticleFlavor.SAND, ParticleFlavor.BARRIER,
                ParticleFlavor.WATER, ParticleFlavor.PLANT, ParticleFlavor.FIRE,
                ParticleFlavor.FLOWER, ParticleFlavor.FOUNTAIN)) {
            Particle falling = new Particle(ParticleFlavor.FIRE);
            falling.lifespan = 4;
            Particle occupied = new Particle(blocker);
            occupied.lifespan = 42;
            falling.fall(neighbors(occupied, new Particle(ParticleFlavor.EMPTY),
                    new Particle(ParticleFlavor.EMPTY), new Particle(ParticleFlavor.EMPTY)));
            assertWithMessage("fall must not enter %s", blocker)
                    .that(occupied.flavor).isEqualTo(blocker);
            assertThat(occupied.lifespan).isEqualTo(42);
            assertThat(falling.flavor).isEqualTo(ParticleFlavor.FIRE);
            assertThat(falling.lifespan).isEqualTo(4);
        }

        Particle barrier = new Particle(ParticleFlavor.BARRIER);
        Particle underBarrier = new Particle(ParticleFlavor.EMPTY);
        underBarrier.lifespan = 3;
        barrier.fall(neighbors(underBarrier, new Particle(ParticleFlavor.EMPTY),
                new Particle(ParticleFlavor.EMPTY), new Particle(ParticleFlavor.EMPTY)));
        assertWithMessage("""
                fall() only looks at Direction.DOWN. It does not special-case BARRIER.
                Barrier immunity belongs in action(), which skips fall for barriers.
                """)
                .that(underBarrier.flavor).isEqualTo(ParticleFlavor.BARRIER);
        assertThat(underBarrier.lifespan).isEqualTo(-1);
        assertThat(barrier.flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(barrier.lifespan).isEqualTo(-1);

        Particle empty = new Particle(ParticleFlavor.EMPTY);
        empty.lifespan = 6;
        Particle underEmpty = new Particle(ParticleFlavor.EMPTY);
        empty.fall(neighbors(underEmpty, new Particle(ParticleFlavor.SAND),
                new Particle(ParticleFlavor.SAND), new Particle(ParticleFlavor.SAND)));
        assertWithMessage("fall() does not look at the mover's flavor, only the down neighbor")
                .that(underEmpty.flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(underEmpty.lifespan).isEqualTo(6);
        assertThat(empty.lifespan).isEqualTo(-1);
    }

    @Test
    @Order(10)
    @Points(6)
    @DisplayName("tick gravity is one step, bottom-up (6 pts)")
    public void tickGravity() {
        ParticleSimulator stack = new ParticleSimulator(1, 3);
        stack.particles[0][0] = new Particle(ParticleFlavor.EMPTY);
        stack.particles[0][1] = new Particle(ParticleFlavor.SAND);
        stack.particles[0][2] = new Particle(ParticleFlavor.SAND);
        stack.tick();
        assertWithMessage("bottom-up tick lets both sand grains fall one cell")
                .that(normalize(stack.toString())).isEqualTo(normalize("""
                .
                s
                s
                """));

        ParticleSimulator both = new ParticleSimulator(2, 3);
        for (int x = 0; x < 2; x++) {
            both.particles[x][0] = new Particle(ParticleFlavor.EMPTY);
            both.particles[x][1] = new Particle(ParticleFlavor.SAND);
            both.particles[x][2] = new Particle(ParticleFlavor.SAND);
        }
        both.tick();
        assertThat(normalize(both.toString())).isEqualTo(normalize("""
                ..
                ss
                ss
                """));

        ParticleSimulator shaft = new ParticleSimulator(1, 6);
        shaft.particles[0][0] = new Particle(ParticleFlavor.BARRIER);
        shaft.particles[0][5] = new Particle(ParticleFlavor.SAND);
        for (int tick = 1; tick <= 4; tick++) {
            shaft.tick();
            assertWithMessage("sand falls exactly one cell on tick %s, not the whole shaft", tick)
                    .that(shaft.particles[0][5 - tick].flavor).isEqualTo(ParticleFlavor.SAND);
            assertThat(countFlavor(shaft, ParticleFlavor.SAND)).isEqualTo(1);
        }
        shaft.tick();
        shaft.tick();
        assertWithMessage("sand rests on the barrier instead of passing through it")
                .that(shaft.particles[0][1].flavor).isEqualTo(ParticleFlavor.SAND);
        assertThat(shaft.particles[0][0].flavor).isEqualTo(ParticleFlavor.BARRIER);

        ParticleSimulator visual = fromBoardString("""
                s.s
                s.s
                ...
                ...
                bbb
                """);
        visual.tick();
        assertBoard(visual, """
                ...
                s.s
                s.s
                ...
                bbb
                """);
        visual.tick();
        assertBoard(visual, """
                ...
                ...
                s.s
                s.s
                bbb
                """);

        for (ParticleFlavor flavor : List.of(ParticleFlavor.SAND, ParticleFlavor.WATER,
                ParticleFlavor.FOUNTAIN, ParticleFlavor.FLOWER, ParticleFlavor.PLANT,
                ParticleFlavor.FIRE)) {
            for (int trial = 0; trial < 30; trial++) {
                ParticleSimulator drop = new ParticleSimulator(3, 4);
                for (int x = 0; x < 3; x++) {
                    drop.particles[x][0] = new Particle(ParticleFlavor.BARRIER);
                }
                drop.particles[1][3] = new Particle(flavor);
                int fullLife = drop.particles[1][3].lifespan;
                drop.tick();
                assertWithMessage("%s should fall exactly one cell and nowhere else", flavor)
                        .that(drop.particles[1][2].flavor).isEqualTo(flavor);
                assertThat(countFlavor(drop, flavor)).isEqualTo(1);
                assertThat(drop.particles[1][3].flavor).isEqualTo(ParticleFlavor.EMPTY);
                assertThat(drop.particles[1][3].lifespan).isEqualTo(-1);
                assertWithMessage("""
                        %s kept lifespan %s. decrementLifespan() runs on the cell being
                        visited, after action(). A particle that moved into an earlier
                        cell is not decremented again on that same tick.
                        """, flavor, drop.particles[1][2].lifespan)
                        .that(drop.particles[1][2].lifespan).isEqualTo(fullLife);
            }
        }

        ParticleSimulator settled = fromBoardString("""
                s
                s
                b
                """);
        String settledBoard = normalize(settled.toString());
        for (int i = 0; i < 5; i++) {
            settled.tick();
            assertBoard(settled, settledBoard);
        }

        ParticleSimulator onWater = fromBoardString("""
                s
                w
                b
                """);
        String onWaterBoard = normalize(onWater.toString());
        for (int i = 0; i < 20; i++) {
            onWater.tick();
            assertBoard(onWater, onWaterBoard);
        }

        ParticleSimulator one = new ParticleSimulator(1, 1);
        one.tick();
        assertThat(one.particles[0][0].flavor).isEqualTo(ParticleFlavor.EMPTY);
    }

    @Test
    @Order(11)
    @Points(5)
    @DisplayName("Barriers stay, unsupported particles fall (5 pts)")
    public void barriersStay() {
        ParticleSimulator official = fromBoardString("""
                s..
                ...
                bs.
                ...
                """);
        official.tick();
        assertBoard(official, """
                ...
                s..
                b..
                .s.
                """);

        Particle sand = new Particle(ParticleFlavor.SAND);
        Particle belowSand = new Particle(ParticleFlavor.EMPTY);
        sand.action(neighbors(belowSand, new Particle(ParticleFlavor.EMPTY),
                new Particle(ParticleFlavor.EMPTY), new Particle(ParticleFlavor.EMPTY)));
        assertThat(belowSand.flavor).isEqualTo(ParticleFlavor.SAND);
        assertThat(sand.flavor).isEqualTo(ParticleFlavor.EMPTY);

        for (int i = 0; i < 20; i++) {
            Particle barrier = new Particle(ParticleFlavor.BARRIER);
            Particle below = new Particle(ParticleFlavor.EMPTY);
            Particle left = new Particle(ParticleFlavor.EMPTY);
            Particle right = new Particle(ParticleFlavor.EMPTY);
            barrier.action(neighbors(below, new Particle(ParticleFlavor.EMPTY), left, right));
            assertWithMessage("action() must not move a BARRIER")
                    .that(barrier.flavor).isEqualTo(ParticleFlavor.BARRIER);
            assertThat(below.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(left.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(right.flavor).isEqualTo(ParticleFlavor.EMPTY);
        }

        String fountain = normalize("""
                ...
                .n.
                bbb
                """);
        ParticleSimulator fountainSim = fromBoardString(fountain);
        for (int i = 0; i < 40; i++) {
            fountainSim.tick();
            assertWithMessage("FOUNTAIN has no flow/grow/burn rule; on a barrier it stays put")
                    .that(normalize(fountainSim.toString())).isEqualTo(fountain);
        }

        String sandShelf = normalize("""
                ...
                .s.
                bbb
                """);
        ParticleSimulator sandSim = fromBoardString(sandShelf);
        for (int i = 0; i < 40; i++) {
            sandSim.tick();
            assertWithMessage("SAND does not slide sideways")
                    .that(normalize(sandSim.toString())).isEqualTo(sandShelf);
        }
    }

    @Test
    @Order(12)
    @Points(6)
    @DisplayName("flow picks one direction with equal probability (6 pts)")
    public void flowPicksOneDirection() {
        int trials = 6000;
        int leftCount = 0;
        int rightCount = 0;
        int stayCount = 0;
        for (int i = 0; i < trials; i++) {
            Particle water = new Particle(ParticleFlavor.WATER);
            water.lifespan = 8;
            Particle left = new Particle(ParticleFlavor.EMPTY);
            Particle right = new Particle(ParticleFlavor.EMPTY);
            Particle up = new Particle(ParticleFlavor.EMPTY);
            Particle down = new Particle(ParticleFlavor.EMPTY);
            water.flow(neighbors(down, up, left, right));

            int waters = 0;
            if (water.flavor == ParticleFlavor.WATER) {
                waters++;
            }
            if (left.flavor == ParticleFlavor.WATER) {
                waters++;
            }
            if (right.flavor == ParticleFlavor.WATER) {
                waters++;
            }
            assertWithMessage("one flow() call moves into at most one empty side")
                    .that(waters).isEqualTo(1);
            assertThat(up.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(down.flavor).isEqualTo(ParticleFlavor.EMPTY);

            if (left.flavor == ParticleFlavor.WATER) {
                leftCount++;
                assertThat(left.lifespan).isEqualTo(8);
                assertThat(water.flavor).isEqualTo(ParticleFlavor.EMPTY);
                assertThat(water.lifespan).isEqualTo(-1);
                assertThat(right.flavor).isEqualTo(ParticleFlavor.EMPTY);
            } else if (right.flavor == ParticleFlavor.WATER) {
                rightCount++;
                assertThat(right.lifespan).isEqualTo(8);
                assertThat(water.lifespan).isEqualTo(-1);
            } else {
                stayCount++;
                assertThat(water.lifespan).isEqualTo(8);
            }
        }
        assertRate("flow left", leftCount, trials, 1.0 / 3.0);
        assertRate("flow right", rightCount, trials, 1.0 / 3.0);
        assertRate("flow stay", stayCount, trials, 1.0 / 3.0);

        int blockedTrials = 6000;
        int blockedStay = 0;
        int blockedRight = 0;
        for (int i = 0; i < blockedTrials; i++) {
            Particle water = new Particle(ParticleFlavor.WATER);
            water.lifespan = 8;
            Particle left = new Particle(ParticleFlavor.SAND);
            left.lifespan = 3;
            Particle right = new Particle(ParticleFlavor.EMPTY);
            Particle up = new Particle(ParticleFlavor.EMPTY);
            Particle down = new Particle(ParticleFlavor.BARRIER);
            water.flow(neighbors(down, up, left, right));
            assertWithMessage("flow must not overwrite SAND, and must not switch to the other side")
                    .that(left.flavor).isEqualTo(ParticleFlavor.SAND);
            assertThat(left.lifespan).isEqualTo(3);
            assertThat(up.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(down.flavor).isEqualTo(ParticleFlavor.BARRIER);
            if (right.flavor == ParticleFlavor.WATER) {
                blockedRight++;
                assertThat(water.flavor).isEqualTo(ParticleFlavor.EMPTY);
            } else {
                blockedStay++;
                assertThat(water.flavor).isEqualTo(ParticleFlavor.WATER);
            }
        }
        assertRate("blocked-left flow stays (stay + failed left)", blockedStay, blockedTrials, 2.0 / 3.0);
        assertRate("blocked-left flow goes right", blockedRight, blockedTrials, 1.0 / 3.0);

        for (ParticleFlavor blocker : List.of(ParticleFlavor.BARRIER, ParticleFlavor.WATER,
                ParticleFlavor.PLANT, ParticleFlavor.FIRE, ParticleFlavor.FLOWER,
                ParticleFlavor.FOUNTAIN, ParticleFlavor.SAND)) {
            for (int i = 0; i < 20; i++) {
                Particle water = new Particle(ParticleFlavor.WATER);
                Particle left = new Particle(blocker);
                Particle right = new Particle(blocker);
                water.flow(neighbors(new Particle(ParticleFlavor.EMPTY),
                        new Particle(ParticleFlavor.EMPTY), left, right));
                assertWithMessage("flow into %s on both sides stays put", blocker)
                        .that(water.flavor).isEqualTo(ParticleFlavor.WATER);
                assertThat(left.flavor).isEqualTo(blocker);
                assertThat(right.flavor).isEqualTo(blocker);
            }
        }
    }

    @Test
    @Order(13)
    @Points(6)
    @DisplayName("Water tick, including fall-before-flow (6 pts)")
    public void waterTick() {
        for (int i = 0; i < 40; i++) {
            Particle water = new Particle(ParticleFlavor.WATER);
            water.lifespan = 4;
            Particle below = new Particle(ParticleFlavor.EMPTY);
            Particle left = new Particle(ParticleFlavor.EMPTY);
            Particle right = new Particle(ParticleFlavor.EMPTY);
            water.action(neighbors(below, new Particle(ParticleFlavor.EMPTY), left, right));
            assertWithMessage("water with empty space below falls and does not also flow")
                    .that(below.flavor).isEqualTo(ParticleFlavor.WATER);
            assertThat(below.lifespan).isEqualTo(4);
            assertThat(water.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(left.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(right.flavor).isEqualTo(ParticleFlavor.EMPTY);
        }

        String falling = normalize("""
                ...
                .w.
                ...
                bbb
                """);
        String fallen = normalize("""
                ...
                ...
                .w.
                bbb
                """);
        for (int i = 0; i < 100; i++) {
            ParticleSimulator sim = fromBoardString(falling);
            sim.tick();
            assertBoard(sim, fallen);
        }

        // Scan is column-major, bottom to top. Water that steps right is visited
        // again; water that steps left is not. A further right step at the edge
        // is blocked by the off-grid barrier.
        // stay                 = 1/3 + 1/9           = 12/27
        // left                 = 1/3                 =  9/27
        // right once           = 1/9 + 1/27          =  4/27
        // right twice          = 1/27 + 1/27         =  2/27
        int trials = 8000;
        String start = """
                s...s
                s.w..
                bbbbb
                """;
        String stay = """
                s....
                s.w.s
                bbbbb
                """;
        String left = """
                s....
                sw..s
                bbbbb
                """;
        String rightOnce = """
                s....
                s..ws
                bbbbb
                """;
        String rightTwice = """
                s...s
                s...w
                bbbbb
                """;
        int stayCount = 0;
        int leftCount = 0;
        int rightOnceCount = 0;
        int rightTwiceCount = 0;
        List<String> unexpected = new ArrayList<>();
        for (int i = 0; i < trials; i++) {
            ParticleSimulator sim = fromBoardString(start);
            sim.tick();
            String actual = normalize(sim.toString());
            if (actual.equals(normalize(stay))) {
                stayCount++;
            } else if (actual.equals(normalize(left))) {
                leftCount++;
            } else if (actual.equals(normalize(rightOnce))) {
                rightOnceCount++;
            } else if (actual.equals(normalize(rightTwice))) {
                rightTwiceCount++;
            } else if (unexpected.size() < 3) {
                unexpected.add(actual);
            }
        }
        assertWithMessage("unexpected water board, for example:\n%s",
                unexpected.isEmpty() ? "" : unexpected.get(0))
                .that(unexpected).isEmpty();
        assertRate("water stays", stayCount, trials, 12.0 / 27.0);
        assertRate("water ends left", leftCount, trials, 9.0 / 27.0);
        assertRate("water moves right once", rightOnceCount, trials, 4.0 / 27.0);
        assertRate("water moves right twice", rightTwiceCount, trials, 2.0 / 27.0);
    }

    @Test
    @Order(14)
    @Points(5)
    @DisplayName("Plant growth shapes (5 pts)")
    public void plantGrowthShapes() {
        requireParticleMethod("grow", Map.class);
        assertSpreadShapes('p', "PLANT");
    }

    @Test
    @Order(15)
    @Points(4)
    @DisplayName("Flower growth shapes (4 pts)")
    public void flowerGrowthShapes() {
        requireParticleMethod("grow", Map.class);
        assertSpreadShapes('z', "FLOWER");
    }

    @Test
    @Order(16)
    @Points(6)
    @DisplayName("grow writes a fresh lifespan into EMPTY only (6 pts)")
    public void growMechanics() {
        requireParticleMethod("grow", Map.class);

        for (int trial = 0; trial < 40; trial++) {
            Particle plant = new Particle(ParticleFlavor.PLANT);
            Particle below = new Particle(ParticleFlavor.EMPTY);
            Particle left = new Particle(ParticleFlavor.EMPTY);
            Particle right = new Particle(ParticleFlavor.EMPTY);
            Particle up = new Particle(ParticleFlavor.EMPTY);
            plant.action(neighbors(below, up, left, right));
            assertWithMessage("a plant with empty space below falls and does not also grow")
                    .that(below.flavor).isEqualTo(ParticleFlavor.PLANT);
            assertThat(below.lifespan).isEqualTo(Particle.PLANT_LIFESPAN);
            assertThat(plant.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(left.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(right.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(up.flavor).isEqualTo(ParticleFlavor.EMPTY);
        }

        int openTrials = 12000;
        int none = 0;
        int upCount = 0;
        int leftCount = 0;
        int rightCount = 0;
        for (int i = 0; i < openTrials; i++) {
            Particle plant = new Particle(ParticleFlavor.PLANT);
            plant.lifespan = 11;
            Particle up = new Particle(ParticleFlavor.EMPTY);
            Particle left = new Particle(ParticleFlavor.EMPTY);
            Particle right = new Particle(ParticleFlavor.EMPTY);
            Particle down = new Particle(ParticleFlavor.EMPTY);
            grow(plant, neighbors(down, up, left, right));
            int sprouts = 0;
            if (up.flavor == ParticleFlavor.PLANT) {
                sprouts++;
                upCount++;
                assertFreshLife(up, Particle.PLANT_LIFESPAN);
            }
            if (left.flavor == ParticleFlavor.PLANT) {
                sprouts++;
                leftCount++;
                assertFreshLife(left, Particle.PLANT_LIFESPAN);
            }
            if (right.flavor == ParticleFlavor.PLANT) {
                sprouts++;
                rightCount++;
                assertFreshLife(right, Particle.PLANT_LIFESPAN);
            }
            assertWithMessage("grow() picks at most one direction")
                    .that(sprouts).isAtMost(1);
            assertWithMessage("grow() must not move the parent and must not change its lifespan")
                    .that(plant.flavor).isEqualTo(ParticleFlavor.PLANT);
            assertThat(plant.lifespan).isEqualTo(11);
            assertWithMessage("grow() has no down direction")
                    .that(down.flavor).isEqualTo(ParticleFlavor.EMPTY);
            if (sprouts == 0) {
                none++;
            }
        }
        assertRate("grow does nothing", none, openTrials, 0.70);
        assertRate("grow up", upCount, openTrials, 0.10);
        assertRate("grow left", leftCount, openTrials, 0.10);
        assertRate("grow right", rightCount, openTrials, 0.10);

        int blockedTrials = 8000;
        int blockedNone = 0;
        int blockedLeft = 0;
        int blockedRight = 0;
        for (int i = 0; i < blockedTrials; i++) {
            Particle plant = new Particle(ParticleFlavor.PLANT);
            plant.lifespan = 11;
            Particle up = new Particle(ParticleFlavor.SAND);
            up.lifespan = 2;
            Particle left = new Particle(ParticleFlavor.EMPTY);
            Particle right = new Particle(ParticleFlavor.EMPTY);
            grow(plant, neighbors(new Particle(ParticleFlavor.BARRIER), up, left, right));
            assertWithMessage("a blocked grow direction is skipped, not replaced with another direction")
                    .that(up.flavor).isEqualTo(ParticleFlavor.SAND);
            assertThat(up.lifespan).isEqualTo(2);
            assertThat(plant.lifespan).isEqualTo(11);
            if (left.flavor == ParticleFlavor.PLANT) {
                blockedLeft++;
                assertFreshLife(left, Particle.PLANT_LIFESPAN);
            } else if (right.flavor == ParticleFlavor.PLANT) {
                blockedRight++;
                assertFreshLife(right, Particle.PLANT_LIFESPAN);
            } else {
                blockedNone++;
            }
        }
        assertRate("grow with UP blocked does nothing", blockedNone, blockedTrials, 0.80);
        assertRate("grow left while UP is blocked", blockedLeft, blockedTrials, 0.10);
        assertRate("grow right while UP is blocked", blockedRight, blockedTrials, 0.10);

        int flowerSeen = 0;
        for (int i = 0; i < 400 && flowerSeen < 30; i++) {
            Particle flower = new Particle(ParticleFlavor.FLOWER);
            flower.lifespan = 3;
            Particle up = new Particle(ParticleFlavor.EMPTY);
            Particle left = new Particle(ParticleFlavor.EMPTY);
            Particle right = new Particle(ParticleFlavor.EMPTY);
            grow(flower, neighbors(new Particle(ParticleFlavor.EMPTY), up, left, right));
            for (Particle sprout : List.of(up, left, right)) {
                if (sprout.flavor == ParticleFlavor.FLOWER) {
                    flowerSeen++;
                    assertWithMessage("a flower sprout gets FLOWER_LIFESPAN, not the parent's remaining life")
                            .that(sprout.lifespan).isEqualTo(Particle.FLOWER_LIFESPAN);
                }
            }
            assertThat(flower.flavor).isEqualTo(ParticleFlavor.FLOWER);
            assertThat(flower.lifespan).isEqualTo(3);
        }
        assertWithMessage("flower grow() produced no sprouts in 400 calls")
                .that(flowerSeen).isAtLeast(30);

        String boxed = """
                sss
                wpw
                bbb
                """;
        for (int i = 0; i < 500; i++) {
            ParticleSimulator sim = fromBoardString(boxed);
            sim.tick();
            assertWithMessage("grow() must not overwrite a neighbor that is not EMPTY\n%s",
                    sim.toString()).that(normalize(sim.toString())).isEqualTo(normalize(boxed));
        }

        for (int trial = 0; trial < 30; trial++) {
            ParticleSimulator sim = fromBoardString("""
                    bbb
                    bpb
                    bbb
                    """);
            for (int i = 0; i < 5; i++) {
                sim.tick();
            }
            int parentLife = sim.particles[1][1].lifespan;
            assertWithMessage("""
                    The boxed plant's lifespan is still %s. tick() must call
                    decrementLifespan() after action(), so five ticks take a plant
                    from 150 down to 145 before any growth is possible.
                    """, parentLife).that(parentLife).isLessThan(Particle.PLANT_LIFESPAN);

            sim.particles[0][1].flavor = ParticleFlavor.EMPTY;
            sim.particles[0][1].lifespan = -1;
            boolean grew = false;
            for (int i = 0; i < 200; i++) {
                sim.tick();
                if (sim.particles[0][1].flavor == ParticleFlavor.PLANT) {
                    grew = true;
                    break;
                }
            }
            assertWithMessage("opened left neighbor never became a PLANT").that(grew).isTrue();
            assertWithMessage("""
                    Sprout lifespan is %s. Growth writes a fresh PLANT_LIFESPAN.
                    The left cell is visited before the parent on this tick, so the
                    sprout is not decremented until the next tick. Parent life was %s.
                    """, sim.particles[0][1].lifespan, parentLife)
                    .that(sim.particles[0][1].lifespan).isEqualTo(Particle.PLANT_LIFESPAN);
        }
    }

    @Test
    @Order(17)
    @Points(6)
    @DisplayName("Lifespan counts down and then dies (6 pts)")
    public void lifespanCountsDownAndDies() {
        requireParticleMethod("decrementLifespan");

        Particle fire = new Particle(ParticleFlavor.FIRE);
        decrementLifespan(fire);
        assertThat(fire.flavor).isEqualTo(ParticleFlavor.FIRE);
        assertThat(fire.lifespan).isEqualTo(Particle.FIRE_LIFESPAN - 1);

        Particle flower = new Particle(ParticleFlavor.FLOWER);
        decrementLifespan(flower);
        assertThat(flower.lifespan).isEqualTo(Particle.FLOWER_LIFESPAN - 1);
        assertThat(flower.flavor).isEqualTo(ParticleFlavor.FLOWER);

        Particle one = new Particle(ParticleFlavor.FIRE);
        one.lifespan = 1;
        decrementLifespan(one);
        assertWithMessage("""
                Lifespan 1 is decremented to 0, and that same call then sees 0 and
                clears the particle to EMPTY with lifespan -1. It must not survive
                the call as a particle whose lifespan is 0.
                """)
                .that(one.flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(one.lifespan).isEqualTo(-1);

        Particle zero = new Particle(ParticleFlavor.PLANT);
        zero.lifespan = 0;
        decrementLifespan(zero);
        assertThat(zero.flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(zero.lifespan).isEqualTo(-1);

        Particle dying = new Particle(ParticleFlavor.FLOWER);
        dying.lifespan = 2;
        decrementLifespan(dying);
        assertThat(dying.flavor).isEqualTo(ParticleFlavor.FLOWER);
        assertThat(dying.lifespan).isEqualTo(1);
        decrementLifespan(dying);
        assertThat(dying.flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(dying.lifespan).isEqualTo(-1);

        for (ParticleFlavor flavor : List.of(ParticleFlavor.SAND, ParticleFlavor.WATER,
                ParticleFlavor.BARRIER, ParticleFlavor.FOUNTAIN, ParticleFlavor.EMPTY)) {
            Particle particle = new Particle(flavor);
            decrementLifespan(particle);
            assertWithMessage("%s with lifespan -1 stays as it is", flavor)
                    .that(particle.flavor).isEqualTo(flavor);
            assertThat(particle.lifespan).isEqualTo(-1);
        }

        Particle agedEmpty = new Particle(ParticleFlavor.EMPTY);
        agedEmpty.lifespan = 4;
        decrementLifespan(agedEmpty);
        assertWithMessage("decrementLifespan() does not look at flavor")
                .that(agedEmpty.flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(agedEmpty.lifespan).isEqualTo(3);

        ParticleSimulator column = new ParticleSimulator(1, 3);
        column.particles[0][0].lifespan = 42;
        column.tick();
        int bottomLife = column.particles[0][0].lifespan;
        if (bottomLife == -1) {
            fail("EMPTY at (0,1) moved into (0,0). action() must return immediately for EMPTY.");
        }
        if (bottomLife == 42) {
            fail("tick() did not call decrementLifespan() after action().");
        }
        assertWithMessage("positive lifespan on an EMPTY cell still counts down")
                .that(bottomLife).isEqualTo(41);
        assertThat(column.particles[0][1].flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(column.particles[0][1].lifespan).isEqualTo(-1);

        ParticleSimulator sim = fromBoardString("fbpbz");
        int ticks = 0;
        sim.tick();
        ticks++;
        assertAlive(sim, 0, ParticleFlavor.FIRE, Particle.FIRE_LIFESPAN - 1);
        assertAlive(sim, 2, ParticleFlavor.PLANT, Particle.PLANT_LIFESPAN - 1);
        assertAlive(sim, 4, ParticleFlavor.FLOWER, Particle.FLOWER_LIFESPAN - 1);

        while (ticks < Particle.FIRE_LIFESPAN - 1) {
            sim.tick();
            ticks++;
        }
        assertAlive(sim, 0, ParticleFlavor.FIRE, 1);
        sim.tick();
        ticks++;
        assertDead(sim, 0);

        while (ticks < Particle.FLOWER_LIFESPAN - 1) {
            sim.tick();
            ticks++;
        }
        assertAlive(sim, 4, ParticleFlavor.FLOWER, 1);
        sim.tick();
        ticks++;
        assertDead(sim, 4);

        while (ticks < Particle.PLANT_LIFESPAN - 1) {
            sim.tick();
            ticks++;
        }
        assertAlive(sim, 2, ParticleFlavor.PLANT, 1);
        sim.tick();
        ticks++;
        assertDead(sim, 2);

        assertThat(sim.particles[1][0].flavor).isEqualTo(ParticleFlavor.BARRIER);
        assertThat(sim.particles[3][0].flavor).isEqualTo(ParticleFlavor.BARRIER);
        assertDead(sim, 0);
        assertDead(sim, 4);
        assertThat(ticks).isEqualTo(Particle.PLANT_LIFESPAN);
    }

    @Test
    @Order(18)
    @Points(6)
    @DisplayName("burn ignites plant and flower independently (6 pts)")
    public void burnIgnitesIndependently() {
        requireParticleMethod("burn", Map.class);
        int trials = 6000;
        int neither = 0;
        int plantOnly = 0;
        int flowerOnly = 0;
        int both = 0;
        for (int i = 0; i < trials; i++) {
            Particle fire = new Particle(ParticleFlavor.FIRE);
            fire.lifespan = 4;
            Particle plant = new Particle(ParticleFlavor.PLANT);
            Particle flower = new Particle(ParticleFlavor.FLOWER);
            Particle sand = new Particle(ParticleFlavor.SAND);
            Particle water = new Particle(ParticleFlavor.WATER);
            water.lifespan = 3;
            burn(fire, neighbors(water, sand, plant, flower));

            assertThat(fire.flavor).isEqualTo(ParticleFlavor.FIRE);
            assertThat(fire.lifespan).isEqualTo(4);
            assertThat(sand.flavor).isEqualTo(ParticleFlavor.SAND);
            assertThat(sand.lifespan).isEqualTo(-1);
            assertThat(water.flavor).isEqualTo(ParticleFlavor.WATER);
            assertThat(water.lifespan).isEqualTo(3);

            boolean plantBurned = plant.flavor == ParticleFlavor.FIRE;
            boolean flowerBurned = flower.flavor == ParticleFlavor.FIRE;
            if (plantBurned) {
                assertThat(plant.lifespan).isEqualTo(Particle.FIRE_LIFESPAN);
            } else {
                assertThat(plant.flavor).isEqualTo(ParticleFlavor.PLANT);
                assertThat(plant.lifespan).isEqualTo(Particle.PLANT_LIFESPAN);
            }
            if (flowerBurned) {
                assertThat(flower.lifespan).isEqualTo(Particle.FIRE_LIFESPAN);
            } else {
                assertThat(flower.flavor).isEqualTo(ParticleFlavor.FLOWER);
                assertThat(flower.lifespan).isEqualTo(Particle.FLOWER_LIFESPAN);
            }
            if (plantBurned && flowerBurned) {
                both++;
            } else if (plantBurned) {
                plantOnly++;
            } else if (flowerBurned) {
                flowerOnly++;
            } else {
                neither++;
            }
        }
        assertRate("neither neighbor burns", neither, trials, 0.36);
        assertRate("only the plant burns", plantOnly, trials, 0.24);
        assertRate("only the flower burns", flowerOnly, trials, 0.24);
        assertRate("both burn", both, trials, 0.16);

        for (int i = 0; i < 500; i++) {
            Particle fire = new Particle(ParticleFlavor.FIRE);
            fire.lifespan = 6;
            Particle otherFire = new Particle(ParticleFlavor.FIRE);
            otherFire.lifespan = 2;
            Particle empty = new Particle(ParticleFlavor.EMPTY);
            Particle barrier = new Particle(ParticleFlavor.BARRIER);
            Particle fountain = new Particle(ParticleFlavor.FOUNTAIN);
            burn(fire, neighbors(fountain, barrier, otherFire, empty));
            assertWithMessage("burn must not refresh an existing fire")
                    .that(otherFire.flavor).isEqualTo(ParticleFlavor.FIRE);
            assertThat(otherFire.lifespan).isEqualTo(2);
            assertThat(empty.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(barrier.flavor).isEqualTo(ParticleFlavor.BARRIER);
            assertThat(fountain.flavor).isEqualTo(ParticleFlavor.FOUNTAIN);
            assertThat(fire.lifespan).isEqualTo(6);
        }
    }

    @Test
    @Order(19)
    @Points(5)
    @DisplayName("Fire falls before burn, and tick ages new fire (5 pts)")
    public void fireFallsBeforeBurn() {
        requireParticleMethod("burn", Map.class);
        for (int i = 0; i < 40; i++) {
            Particle fire = new Particle(ParticleFlavor.FIRE);
            Particle below = new Particle(ParticleFlavor.EMPTY);
            Particle plant = new Particle(ParticleFlavor.PLANT);
            fire.action(neighbors(below, new Particle(ParticleFlavor.EMPTY),
                    plant, new Particle(ParticleFlavor.EMPTY)));
            assertWithMessage("fire with empty space below falls and does not burn on the way")
                    .that(below.flavor).isEqualTo(ParticleFlavor.FIRE);
            assertThat(below.lifespan).isEqualTo(Particle.FIRE_LIFESPAN);
            assertThat(fire.flavor).isEqualTo(ParticleFlavor.EMPTY);
            assertThat(plant.flavor).isEqualTo(ParticleFlavor.PLANT);
            assertThat(plant.lifespan).isEqualTo(Particle.PLANT_LIFESPAN);
        }

        // Plant is to the right, so it is visited after the fire. A successful
        // burn is then decremented on that same visit: 10 becomes 9.
        assertFireSpread("""
                bb
                fp
                bb
                """, 0, 1, 9);
        // Plant is to the left, so it was already visited. A successful burn
        // stays at FIRE_LIFESPAN until the next tick.
        assertFireSpread("""
                bb
                pf
                bb
                """, 1, 0, Particle.FIRE_LIFESPAN);
    }

    private static void assertFireSpread(String board, int fireX, int plantX, int burnedLife) {
        int trials = 4000;
        int burned = 0;
        for (int i = 0; i < trials; i++) {
            ParticleSimulator sim = fromBoardString(board);
            sim.tick();
            Particle fire = sim.particles[fireX][1];
            Particle plant = sim.particles[plantX][1];
            assertWithMessage("boxed fire cannot fall, so it stays and ages by one")
                    .that(fire.flavor).isEqualTo(ParticleFlavor.FIRE);
            assertThat(fire.lifespan).isEqualTo(Particle.FIRE_LIFESPAN - 1);
            if (plant.flavor == ParticleFlavor.FIRE) {
                burned++;
                assertWithMessage("""
                        Burned neighbor lifespan is %s, expected %s.
                        burn() sets FIRE_LIFESPAN. tick() then decrements a cell only
                        when that cell's own visit happens. This neighbor is %s the fire.
                        """, plant.lifespan, burnedLife, plantX > fireX ? "after" : "before")
                        .that(plant.lifespan).isEqualTo(burnedLife);
            } else {
                assertThat(plant.flavor).isEqualTo(ParticleFlavor.PLANT);
                assertThat(plant.lifespan).isEqualTo(Particle.PLANT_LIFESPAN - 1);
            }
            for (int x = 0; x < sim.width; x++) {
                assertThat(sim.particles[x][0].flavor).isEqualTo(ParticleFlavor.BARRIER);
                assertThat(sim.particles[x][2].flavor).isEqualTo(ParticleFlavor.BARRIER);
            }
        }
        assertRate("adjacent plant burns", burned, trials, 0.40);
    }

    private static void assertSpreadShapes(char symbol, String label) {
        String s = String.valueOf(symbol);
        String start = grid("...", "." + s + ".", "bbb");
        List<String> valid = List.of(
                start,
                grid("...", s + s + ".", "bbb"),
                grid("." + s + ".", "." + s + ".", "bbb"),
                grid(s + s + ".", "." + s + ".", "bbb"),
                grid("...", "." + s + s, "bbb"),
                grid(".." + s, "." + s + s, "bbb"),
                grid("." + s + ".", "." + s + s, "bbb"),
                grid("." + s + s, "." + s + s, "bbb"));
        Set<String> validSet = new HashSet<>(valid);
        Set<String> observed = new HashSet<>();
        for (int i = 0; i < 20000; i++) {
            ParticleSimulator sim = fromBoardString(start);
            sim.tick();
            observed.add(normalize(sim.toString()));
        }

        StringBuilder problems = new StringBuilder();
        for (String expected : valid) {
            if (!observed.contains(expected)) {
                problems.append("Missing ").append(label).append(" state:\n").append(expected).append('\n');
            }
        }
        int shown = 0;
        for (String actual : observed) {
            if (!validSet.contains(actual) && shown < 6) {
                problems.append("Unexpected ").append(label).append(" state:\n").append(actual).append('\n');
                shown++;
            }
        }
        if (problems.length() > 0) {
            fail(label + """
                     spread after one tick does not match the spec shapes.
                    action() calls grow() only after fall(), and only into EMPTY.
                    A sprout in a cell that this tick has not visited yet still
                    gets action() on that same tick.
                    """ + problems);
        }
    }

    private static void assertEmptyGrid(int width, int height) {
        ParticleSimulator sim = new ParticleSimulator(width, height);
        assertThat(sim.width).isEqualTo(width);
        assertThat(sim.height).isEqualTo(height);
        assertThat(sim.particles).hasLength(width);
        Set<Particle> seen = new HashSet<>();
        for (int x = 0; x < width; x++) {
            assertWithMessage("column %s length", x).that(sim.particles[x]).hasLength(height);
            for (int y = 0; y < height; y++) {
                Particle particle = sim.particles[x][y];
                assertWithMessage("(%s,%s) is null", x, y).that(particle).isNotNull();
                assertWithMessage("(%s,%s) flavor", x, y)
                        .that(particle.flavor).isEqualTo(ParticleFlavor.EMPTY);
                assertWithMessage("(%s,%s) lifespan", x, y).that(particle.lifespan).isEqualTo(-1);
                assertWithMessage("(%s,%s) reuses another cell's particle", x, y)
                        .that(seen.add(particle)).isTrue();
            }
        }
    }

    private static void assertCorner(ParticleSimulator sim, int x, int y,
                                     Direction inBoundA, Direction inBoundB) {
        Map<Direction, Particle> neighbors = sim.getNeighbors(x, y);
        assertNeighborMap(neighbors);
        Set<Direction> real = Set.of(inBoundA, inBoundB);
        for (Direction direction : Direction.values()) {
            Particle neighbor = neighbors.get(direction);
            if (real.contains(direction)) {
                int nx = x + dx(direction);
                int ny = y + dy(direction);
                assertWithMessage("(%s,%s) %s", x, y, direction)
                        .that(neighbor).isSameInstanceAs(sim.particles[nx][ny]);
            } else {
                assertOffGrid(sim, neighbor);
            }
        }
    }

    private static void assertNeighborMap(Map<Direction, Particle> neighbors) {
        assertThat(neighbors).isNotNull();
        assertThat(neighbors.keySet()).containsExactlyElementsIn(Arrays.asList(Direction.values()));
        for (Direction direction : Direction.values()) {
            assertWithMessage("%s neighbor is null", direction).that(neighbors.get(direction)).isNotNull();
        }
    }

    private static void assertOffGrid(ParticleSimulator sim, Particle neighbor) {
        assertThat(neighbor).isNotNull();
        assertWithMessage("off-grid neighbor should be a dummy BARRIER, not a grid cell")
                .that(neighbor.flavor).isEqualTo(ParticleFlavor.BARRIER);
        assertThat(neighbor.lifespan).isEqualTo(-1);
        for (int x = 0; x < sim.width; x++) {
            for (int y = 0; y < sim.height; y++) {
                assertWithMessage("off-grid neighbor aliases (%s,%s)", x, y)
                        .that(neighbor).isNotSameInstanceAs(sim.particles[x][y]);
            }
        }
    }

    private static int dx(Direction direction) {
        return switch (direction) {
            case LEFT -> -1;
            case RIGHT -> 1;
            case UP, DOWN -> 0;
        };
    }

    private static int dy(Direction direction) {
        return switch (direction) {
            case DOWN -> -1;
            case UP -> 1;
            case LEFT, RIGHT -> 0;
        };
    }

    private static List<ParticleFlavor> flavors(ParticleSimulator sim) {
        List<ParticleFlavor> flavors = new ArrayList<>();
        for (int x = 0; x < sim.width; x++) {
            for (int y = 0; y < sim.height; y++) {
                flavors.add(sim.particles[x][y].flavor);
            }
        }
        return flavors;
    }

    private static int countFlavor(ParticleSimulator sim, ParticleFlavor flavor) {
        int count = 0;
        for (int x = 0; x < sim.width; x++) {
            for (int y = 0; y < sim.height; y++) {
                if (sim.particles[x][y].flavor == flavor) {
                    count++;
                }
            }
        }
        return count;
    }

    private static void assertFreshLife(Particle sprout, int lifespan) {
        assertWithMessage("""
                A sprout's lifespan is %s, expected %s.
                grow() must set the neighbor's lifespan from LIFESPANS, not leave the old value.
                """, sprout.lifespan, lifespan)
                .that(sprout.lifespan).isEqualTo(lifespan);
    }

    private static void assertAlive(ParticleSimulator sim, int x, ParticleFlavor flavor, int lifespan) {
        Particle particle = sim.particles[x][0];
        assertWithMessage("cell %s flavor", x).that(particle.flavor).isEqualTo(flavor);
        assertWithMessage("%s lifespan", flavor).that(particle.lifespan).isEqualTo(lifespan);
    }

    private static void assertDead(ParticleSimulator sim, int x) {
        assertWithMessage("cell %s should have died", x)
                .that(sim.particles[x][0].flavor).isEqualTo(ParticleFlavor.EMPTY);
        assertThat(sim.particles[x][0].lifespan).isEqualTo(-1);
    }

    private static void assertColor(ParticleFlavor flavor, int lifespan, Color expected) {
        Particle particle = new Particle(flavor);
        particle.lifespan = lifespan;
        assertWithMessage("Task 18 color for %s at lifespan %s", flavor, lifespan)
                .that(particle.color()).isEqualTo(expected);
    }

    private static Color plantColor(int lifespan) {
        double ratio = (double) Math.max(0, Math.min(lifespan, Particle.PLANT_LIFESPAN))
                / Particle.PLANT_LIFESPAN;
        int green = 120 + (int) Math.round((255 - 120) * ratio);
        return new Color(0, green, 0);
    }

    private static Color flowerColor(int lifespan) {
        double ratio = (double) Math.max(0, Math.min(lifespan, Particle.FLOWER_LIFESPAN))
                / Particle.FLOWER_LIFESPAN;
        int red = 120 + (int) Math.round((255 - 120) * ratio);
        int green = 70 + (int) Math.round((141 - 70) * ratio);
        int blue = 80 + (int) Math.round((161 - 80) * ratio);
        return new Color(red, green, blue);
    }

    private static Color fireColor(int lifespan) {
        double ratio = (double) Math.max(0, Math.min(lifespan, Particle.FIRE_LIFESPAN))
                / Particle.FIRE_LIFESPAN;
        int red = (int) Math.round(255 * ratio);
        return new Color(red, 0, 0);
    }

    private static void assertBoard(ParticleSimulator sim, String expected) {
        assertWithMessage("board\nactual:\n%s\nexpected:\n%s", sim.toString(), normalize(expected))
                .that(normalize(sim.toString())).isEqualTo(normalize(expected));
    }

    private static ParticleSimulator fromBoardString(String board) {
        String[] lines = normalize(board).split("\\R");
        int height = lines.length;
        int width = lines[0].length();
        ParticleSimulator sim = new ParticleSimulator(width, height);
        for (int row = 0; row < height; row++) {
            if (lines[row].length() != width) {
                fail("test board is not rectangular:\n" + board);
            }
            for (int x = 0; x < width; x++) {
                char symbol = lines[row].charAt(x);
                ParticleFlavor flavor = ParticleSimulator.LETTER_TO_PARTICLE.get(symbol);
                if (flavor == null) {
                    fail("test board has unknown symbol '" + symbol + "'");
                }
                sim.particles[x][height - 1 - row] = new Particle(flavor);
            }
        }
        return sim;
    }

    private static String grid(String... rowsTopToBottom) {
        return String.join("\n", rowsTopToBottom) + "\n";
    }

    private static String normalize(String board) {
        String[] lines = board.strip().split("\\R");
        StringBuilder out = new StringBuilder();
        for (String line : lines) {
            if (!line.isBlank()) {
                out.append(line.strip()).append('\n');
            }
        }
        return out.toString();
    }

    private static Map<Direction, Particle> neighbors(Particle down, Particle up,
                                                      Particle left, Particle right) {
        Map<Direction, Particle> map = new HashMap<>();
        map.put(Direction.DOWN, down);
        map.put(Direction.UP, up);
        map.put(Direction.LEFT, left);
        map.put(Direction.RIGHT, right);
        return map;
    }

    private static void assertRate(String what, int count, int trials, double probability) {
        double mean = trials * probability;
        double sd = Math.sqrt(mean * (1.0 - probability));
        int low = (int) Math.floor(mean - RATE_Z * sd);
        int high = (int) Math.ceil(mean + RATE_Z * sd);
        low = Math.max(0, low);
        high = Math.min(trials, high);
        if (count < low || count > high) {
            fail(String.format(
                    "%s happened %d times out of %d. Expected about %.1f (%.1f%%). Acceptable range is [%d, %d].",
                    what, count, trials, mean, probability * 100.0, low, high));
        }
    }

    private static void requireParticleMethod(String name, Class<?>... parameterTypes) {
        try {
            Particle.class.getDeclaredMethod(name, parameterTypes);
        } catch (NoSuchMethodException e) {
            fail("Missing Particle." + signature(name, parameterTypes)
                    + ". The hard-mode spec requires this method.");
        }
    }

    private static void grow(Particle particle, Map<Direction, Particle> neighbors) {
        invoke(particle, "grow", neighbors);
    }

    private static void burn(Particle particle, Map<Direction, Particle> neighbors) {
        invoke(particle, "burn", neighbors);
    }

    private static void decrementLifespan(Particle particle) {
        invoke(particle, "decrementLifespan");
    }

    private static void invoke(Particle particle, String name, Object... args) {
        Class<?>[] types = new Class<?>[args.length];
        for (int i = 0; i < args.length; i++) {
            types[i] = args[i] instanceof Map ? Map.class : args[i].getClass();
        }
        Method method;
        try {
            method = Particle.class.getDeclaredMethod(name, types);
        } catch (NoSuchMethodException e) {
            fail("Missing Particle." + signature(name, types) + ".");
            return;
        }
        try {
            method.setAccessible(true);
            method.invoke(particle, args);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (cause instanceof Error error) {
                throw error;
            }
            fail(name + " threw " + cause);
        } catch (IllegalAccessException e) {
            fail("Could not call " + name + ": " + e.getMessage());
        }
    }

    private static String signature(String name, Class<?>... types) {
        StringBuilder text = new StringBuilder(name).append('(');
        for (int i = 0; i < types.length; i++) {
            if (i > 0) {
                text.append(", ");
            }
            text.append(types[i].getSimpleName());
        }
        return text.append(')').toString();
    }
}
