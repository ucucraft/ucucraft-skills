package com.ucucraft.skills.traveller;

import static org.junit.jupiter.api.Assertions.*;

import com.ucucraft.skills.traveller.VisitedLand.Step;
import org.junit.jupiter.api.Test;

class VisitedLandTest {

    @Test void newLandOnceAndCirclesNever() {
        var land = new VisitedLand(new long[0]);
        assertEquals(Step.NEW, land.enter(1));
        assertEquals(Step.SAME, land.enter(1));
        assertEquals(Step.NEW, land.enter(2));
        for (int lap = 0; lap < 5; lap++) {
            assertEquals(Step.RECENT, land.enter(1));
            assertEquals(Step.RECENT, land.enter(2));
        }
        for (long far = 10; far < 10 + VisitedLand.RECENT; far++) assertEquals(Step.NEW, land.enter(far));
        assertEquals(Step.AGAIN, land.enter(1), "back after a long way round");
    }

    @Test void remembersWhatWasSaved() {
        var land = new VisitedLand(new long[0]);
        land.enter(7);
        assertEquals(Step.AGAIN, new VisitedLand(land.save()).enter(7));
    }

    @Test void squaresDifferByPlaceAndWorld() {
        assertEquals(VisitedLand.cell(5, 0, 0, 256), VisitedLand.cell(5, 255, 255, 256));
        assertNotEquals(VisitedLand.cell(5, 0, 0, 256), VisitedLand.cell(5, -1, 0, 256));
        assertNotEquals(VisitedLand.cell(5, 0, -300, 256), VisitedLand.cell(5, -300, 0, 256));
        assertNotEquals(VisitedLand.cell(5, 0, 0, 256), VisitedLand.cell(6, 0, 0, 256));
    }
}
