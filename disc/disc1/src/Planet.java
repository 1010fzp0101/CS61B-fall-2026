/**
 * Discussion 01, question 1.
 *
 * Translate this Python class into Java. x, y, and mass are doubles.
 * Use camelCase for method names.
 *
 *     import math
 *
 *     class Planet:
 *         def __init__(self, x, y, mass):
 *             self.x = x
 *             self.y = y
 *             self.mass = mass
 *
 *         def distance_to(self, other):
 *             return math.sqrt(
 *                 (other.x - self.x)**2 +
 *                 (other.y - self.y)**2)
 *
 *         @staticmethod
 *         def sum_mass(p1, p2):
 *             return p1.mass + p2.mass
 *
 *     p1 = Planet(5, 10, 100)
 *     p2 = Planet(1, 2, 200)
 *     p1.distance_to(p2)
 *     Planet.sum_mass(p1, p2)
 */
public class Planet {
    public double x;
    public double y;
    public double mass;

    public Planet(double x, double y, double mass) {
        this.x = x;
        this.y = y;
        this.mass = mass;
    }

    /** Euclidean distance from this planet to other. */
    public double distanceTo(Planet other) {
        return Math.sqrt(Math.pow(x - other.x, 2) + Math.pow(y - other.y, 2));
    }

    /** Returns the sum of the two planets' masses. */
    public static double sumMass(Planet p1, Planet p2) {
        return p1.mass + p2.mass;
    }
}
