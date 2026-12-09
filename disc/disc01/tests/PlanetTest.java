import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static com.google.common.truth.Truth.assertThat;

public class PlanetTest {
    @Test
    @DisplayName("constructor stores x, y, and mass")
    public void testConstructor() {
        Planet p = new Planet(5, 10, 100);
        assertThat(p.x).isEqualTo(5);
        assertThat(p.y).isEqualTo(10);
        assertThat(p.mass).isEqualTo(100);
    }

    @Test
    @DisplayName("distanceTo matches the worksheet example")
    public void testDistanceExample() {
        Planet p1 = new Planet(5, 10, 100);
        Planet p2 = new Planet(1, 2, 200);
        assertThat(p1.distanceTo(p2)).isWithin(1e-9).of(Math.sqrt(80));
        assertThat(p2.distanceTo(p1)).isWithin(1e-9).of(Math.sqrt(80));
    }

    @Test
    @DisplayName("distanceTo a planet at the same point is 0")
    public void testDistanceZero() {
        Planet p = new Planet(-3.5, 2, 10);
        Planet same = new Planet(-3.5, 2, 99);
        assertThat(p.distanceTo(same)).isWithin(1e-9).of(0);
    }

    @Test
    @DisplayName("sumMass adds the two masses")
    public void testSumMass() {
        Planet p1 = new Planet(5, 10, 100);
        Planet p2 = new Planet(1, 2, 200);
        assertThat(Planet.sumMass(p1, p2)).isEqualTo(300);
        assertThat(Planet.sumMass(p2, p1)).isEqualTo(300);
        assertThat(Planet.sumMass(new Planet(0, 0, -5), new Planet(0, 0, 2))).isEqualTo(-3);
    }
}
