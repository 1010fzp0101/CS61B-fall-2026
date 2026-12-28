import main.TimeSeries;

import org.junit.jupiter.api.Test;

import java.sql.Time;
import java.util.ArrayList;
import java.util.List;

import static com.google.common.truth.Truth.assertThat;

/** Unit Tests for the TimeSeries class.
 *  @author Josh Hug
 */
public class TimeSeriesTest {
    @Test
    public void testFromSpec() {
        TimeSeries catPopulation = new TimeSeries();
        catPopulation.put(1991, 0.0);
        catPopulation.put(1992, 100.0);
        catPopulation.put(1994, 200.0);

        TimeSeries dogPopulation = new TimeSeries();
        dogPopulation.put(1994, 400.0);
        dogPopulation.put(1995, 500.0);

        TimeSeries totalPopulation = catPopulation.plus(dogPopulation);
        // expected: 1991: 0,
        //           1992: 100
        //           1994: 600
        //           1995: 500

        List<Integer> expectedYears = new ArrayList<>();
        expectedYears.add(1991);
        expectedYears.add(1992);
        expectedYears.add(1994);
        expectedYears.add(1995);

        assertThat(totalPopulation.years()).isEqualTo(expectedYears);

        List<Double> expectedTotal = new ArrayList<>();
        expectedTotal.add(0.0);
        expectedTotal.add(100.0);
        expectedTotal.add(600.0);
        expectedTotal.add(500.0);

        for (int i = 0; i < expectedTotal.size(); i += 1) {
            assertThat(totalPopulation.data().get(i)).isWithin(1E-10).of(expectedTotal.get(i));
        }
    }

    @Test
    public void startEndYearTest() {
        TimeSeries catPopulation = new TimeSeries();
        catPopulation.put(1991, 0.0);
        catPopulation.put(1992, 100.0);
        catPopulation.put(1994, 200.0);
        catPopulation.put(1995, 200.0);
        catPopulation.put(1996, 200.0);

        TimeSeries ts = new TimeSeries(catPopulation, 1992, 1995);

        TimeSeries expected = new TimeSeries();
        expected.put(1992, 100.0);
        expected.put(1994, 200.0);
        expected.put(1995, 200.0);

        assertThat(ts.years()).isEqualTo(expected.years());
        for (int i = 0; i < expected.size(); i += 1) {
            assertThat(ts.data().get(i)).isWithin(1E-10).of(expected.data().get(i));
        }
    }

    @Test
    public void testEmptyBasic() {
        TimeSeries catPopulation = new TimeSeries();
        TimeSeries dogPopulation = new TimeSeries();

        assertThat(catPopulation.years()).isEmpty();
        assertThat(catPopulation.data()).isEmpty();

        TimeSeries totalPopulation = catPopulation.plus(dogPopulation);

        assertThat(totalPopulation.years()).isEmpty();
        assertThat(totalPopulation.data()).isEmpty();
    }

    @Test
    public void testPlus() {
        TimeSeries catPopulation = new TimeSeries();
        catPopulation.put(1991, 0.0);
        catPopulation.put(1992, 100.0);
        catPopulation.put(1994, 200.0);

        TimeSeries dogPopulation = new TimeSeries();
        dogPopulation.put(1994, 400.0);
        dogPopulation.put(1995, 500.0);

        TimeSeries plusVal = catPopulation.plus(dogPopulation);

        TimeSeries expectedTotal = new TimeSeries();
        expectedTotal.put(1991, 0.0);
        expectedTotal.put(1992, 100.0);
        expectedTotal.put(1994, 600.0);
        expectedTotal.put(1995, 500.0);

        assertThat(plusVal.years()).isEqualTo(expectedTotal.years());
        for (int i = 0; i < expectedTotal.size(); i += 1) {
            assertThat(plusVal.data().get(i)).isWithin(1E-10).of(expectedTotal.data().get(i));
        }
    }

    @Test
    public void testDivide() {
        TimeSeries catPopulation = new TimeSeries();
        catPopulation.put(1991, 0.0);
        catPopulation.put(1992, 100.0);
        catPopulation.put(1994, 200.0);

        TimeSeries dogPopulation = new TimeSeries();
        dogPopulation.put(1991, 10.0);
        dogPopulation.put(1992, 10.0);
        dogPopulation.put(1994, 100.0);
        dogPopulation.put(1995, 500.0);

        TimeSeries plusVal = catPopulation.dividedBy(dogPopulation);

        TimeSeries expectedTotal = new TimeSeries();
        expectedTotal.put(1991, 0.0);
        expectedTotal.put(1992, 10.0);
        expectedTotal.put(1994, 2.0);

        assertThat(plusVal.years()).isEqualTo(expectedTotal.years());
        for (int i = 0; i < expectedTotal.size(); i += 1) {
            assertThat(plusVal.data().get(i)).isWithin(1E-10).of(expectedTotal.data().get(i));
        }
    }
} 