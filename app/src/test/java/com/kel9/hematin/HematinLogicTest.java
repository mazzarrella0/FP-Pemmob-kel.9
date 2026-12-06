package com.kel9.hematin;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.kel9.hematin.domain.FuelCalculationResult;
import com.kel9.hematin.domain.FuelCalculator;
import com.kel9.hematin.sensor.DrivingPatternAnalyzer;
import com.kel9.hematin.service.RoutingAndGeocodingService;

import org.junit.Test;

public class HematinLogicTest {

    @Test
    public void fuelCalculator_matchesPlanflowFormula() {
        // Liter = 45 km / 15 km/L = 3.0 L
        // Biaya = 3.0 L * Rp10.000 = Rp30.000 (PP = Rp60.000)
        FuelCalculationResult res = FuelCalculator.calculate(45.0, 15.0, 10000.0);
        assertEquals(3.0, res.estimatedLiters, 0.0001);
        assertEquals(30000.0, res.estimatedCostRp, 0.01);
        assertEquals(6.0, res.roundTripLiters, 0.0001);
        assertEquals(60000.0, res.roundTripCostRp, 0.01);
    }

    @Test(expected = IllegalArgumentException.class)
    public void fuelCalculator_rejectsZeroEfficiency() {
        FuelCalculator.calculate(10.0, 0.0, 10000.0);
    }

    @Test
    public void drivingPatternAnalyzer_classifiesSensorEventsCorrectly() {
        assertEquals(
                DrivingPatternAnalyzer.PATTERN_STABLE,
                DrivingPatternAnalyzer.evaluateDrivingPattern(0.5f, 0.8f, 0.2f)
        );
        assertEquals(
                DrivingPatternAnalyzer.PATTERN_SUDDEN_ACCEL,
                DrivingPatternAnalyzer.evaluateDrivingPattern(3.6f, 3.7f, 0.2f)
        );
        assertEquals(
                DrivingPatternAnalyzer.PATTERN_HARSH_BRAKE,
                DrivingPatternAnalyzer.evaluateDrivingPattern(-3.8f, 3.8f, 0.2f)
        );
        assertEquals(
                DrivingPatternAnalyzer.PATTERN_DIRECTION_CHANGE,
                DrivingPatternAnalyzer.evaluateDrivingPattern(0.4f, 0.6f, 1.8f)
        );
    }

    @Test
    public void compassAndLightAnalyzer_mapsValuesAccurately() {
        assertEquals("Utara (U)", DrivingPatternAnalyzer.azimuthToCardinalDirection(0f));
        assertEquals("Timur (T)", DrivingPatternAnalyzer.azimuthToCardinalDirection(90f));
        assertEquals("Selatan (S)", DrivingPatternAnalyzer.azimuthToCardinalDirection(180f));
        assertEquals("Barat (B)", DrivingPatternAnalyzer.azimuthToCardinalDirection(270f));
        assertTrue(DrivingPatternAnalyzer.describeLightCondition(15f).contains("Gelap"));
        assertTrue(DrivingPatternAnalyzer.describeLightCondition(250f).contains("Terang"));
    }

    @Test
    public void haversineDistance_itsToJuandaReasonableRange() {
        double km = RoutingAndGeocodingService.haversineKm(-7.2819, 112.7953, -7.3798, 112.7869);
        assertTrue("Expected ~10.9 km straight-line distance", km > 9.5 && km < 12.5);
    }
}
