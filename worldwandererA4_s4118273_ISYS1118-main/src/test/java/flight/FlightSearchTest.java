package flight;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class FlightSearchTest {

    // Helper to assert that fields are unchanged (null/0) on failure
    private void assertUnchangedNewObject(FlightSearch fs) {
        assertNull(fs.getDepartureDate());
        assertNull(fs.getDepartureAirportCode());
        assertFalse(fs.isEmergencyRowSeating());
        assertNull(fs.getReturnDate());
        assertNull(fs.getDestinationAirportCode());
        assertNull(fs.getSeatingClass());
        assertEquals(0, fs.getAdultPassengerCount());
        assertEquals(0, fs.getChildPassengerCount());
        assertEquals(0, fs.getInfantPassengerCount());
    }

    // Helper to assert fields match inputs on success
    private void assertFields(
            FlightSearch fs,
            String depDate, String depCode, boolean emergency,
            String retDate, String destCode, String seatClass,
            int a, int c, int i) {

        assertEquals(depDate, fs.getDepartureDate());
        assertEquals(depCode, fs.getDepartureAirportCode());
        assertEquals(emergency, fs.isEmergencyRowSeating());
        assertEquals(retDate, fs.getReturnDate());
        assertEquals(destCode, fs.getDestinationAirportCode());
        assertEquals(seatClass, fs.getSeatingClass());
        assertEquals(a, fs.getAdultPassengerCount());
        assertEquals(c, fs.getChildPassengerCount());
        assertEquals(i, fs.getInfantPassengerCount());
    }

    // Choose safe future dates for your environment
    private final String D1 = "20/11/2025"; // departure
    private final String R1 = "22/11/2025"; // return
    private final String SAME_DAY = "20/11/2025";

    // ------------------ C1: Total passengers 1..9 ------------------
    @Test @DisplayName("C1: total passengers boundaries")
    void c1_totalPassengers() {
        FlightSearch fs = new FlightSearch();

        // total=0 -> invalid
        assertFalse(fs.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 0, 0, 0));
        assertUnchangedNewObject(fs);

        // total=1 -> valid
        assertTrue(fs.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 1, 0, 0));
        assertFields(fs, D1, "mel", false, R1, "syd", "economy", 1, 0, 0);

        // total=10 -> invalid
        FlightSearch fs2 = new FlightSearch();
        assertFalse(fs2.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 9, 1, 0));
        assertUnchangedNewObject(fs2);
    }

    // ------------------ C2: Children not in emergency or first ------------------
    @Test @DisplayName("C2: children + emergency/first restrictions")
    void c2_childrenEmergencyFirst() {
        FlightSearch fs = new FlightSearch();

        // emergency with child -> invalid
        assertFalse(fs.runFlightSearch(D1, "mel", true, R1, "syd", "economy", 1, 1, 0));
        assertUnchangedNewObject(fs);

        // first class with child -> invalid
        assertFalse(fs.runFlightSearch(D1, "mel", false, R1, "syd", "first", 1, 1, 0));
        assertUnchangedNewObject(fs);

        // economy non-emergency with child -> valid (if other rules ok)
        assertTrue(fs.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 1, 1, 0));
        assertFields(fs, D1, "mel", false, R1, "syd", "economy", 1, 1, 0);
    }

    // ------------------ C3: Infants not in emergency or business ------------------
    @Test @DisplayName("C3: infants + emergency/business restrictions")
    void c3_infantsEmergencyBusiness() {
        FlightSearch fs = new FlightSearch();

        // emergency with infant -> invalid
        assertFalse(fs.runFlightSearch(D1, "mel", true, R1, "syd", "economy", 1, 0, 1));
        assertUnchangedNewObject(fs);

        // business class with infant -> invalid
        assertFalse(fs.runFlightSearch(D1, "mel", false, R1, "syd", "business", 1, 0, 1));
        assertUnchangedNewObject(fs);

        // economy non-emergency with infant -> valid (if other rules ok)
        assertTrue(fs.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 1, 0, 1));
        assertFields(fs, D1, "mel", false, R1, "syd", "economy", 1, 0, 1);
    }

    // ------------------ C4: ≤ 2 children per adult ------------------
    @Test @DisplayName("C4: children per adult (<= 2 * adults)")
    void c4_childrenPerAdult() {
        FlightSearch fs = new FlightSearch();

        // adult=1, child=2 -> valid
        assertTrue(fs.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 1, 2, 0));
        assertFields(fs, D1, "mel", false, R1, "syd", "economy", 1, 2, 0);

        // adult=1, child=3 -> invalid
        FlightSearch fs2 = new FlightSearch();
        assertFalse(fs2.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 1, 3, 0));
        assertUnchangedNewObject(fs2);
    }

    // ------------------ C5: ≤ 1 infant per adult ------------------
    @Test @DisplayName("C5: infants per adult (<= adults)")
    void c5_infantPerAdult() {
        FlightSearch fs = new FlightSearch();

        // adult=1, infant=1 -> valid (not business/emergency)
        assertTrue(fs.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 1, 0, 1));
        assertFields(fs, D1, "mel", false, R1, "syd", "economy", 1, 0, 1);

        // adult=1, infant=2 -> invalid
        FlightSearch fs2 = new FlightSearch();
        assertFalse(fs2.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 1, 0, 2));
        assertUnchangedNewObject(fs2);
    }

    // ------------------ C6: departure not in past (today allowed) ------------------
    @Test @DisplayName("C6: departure not in past")
    void c6_departureNotPast() {
        FlightSearch fs = new FlightSearch();

        // change to a clearly past date; this should fail
        assertFalse(fs.runFlightSearch("01/01/2020", "mel", false, "05/01/2020", "syd", "economy", 1, 0, 0));
        assertUnchangedNewObject(fs);

        // D1 is future -> valid
        assertTrue(fs.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 1, 0, 0));
        assertFields(fs, D1, "mel", false, R1, "syd", "economy", 1, 0, 0);
    }

    // ------------------ C7: strict date format and validity ------------------
    @Test @DisplayName("C7: strict date validation (format & real date)")
    void c7_strictDates() {
        FlightSearch fs = new FlightSearch();

        // invalid date (April has 30 days)
        assertFalse(fs.runFlightSearch("31/04/2026", "mel", false, "01/05/2026", "syd", "economy", 1, 0, 0));
        assertUnchangedNewObject(fs);

        // non-leap-year 29 Feb -> invalid
        FlightSearch fs2 = new FlightSearch();
        assertFalse(fs2.runFlightSearch("29/02/2026", "mel", false, "01/03/2026", "syd", "economy", 1, 0, 0));
        assertUnchangedNewObject(fs2);

        // leap-year valid example
        FlightSearch fs3 = new FlightSearch();
        assertTrue(fs3.runFlightSearch("29/02/2028", "mel", false, "01/03/2028", "syd", "economy", 1, 0, 0));
        assertFields(fs3, "29/02/2028", "mel", false, "01/03/2028", "syd", "economy", 1, 0, 0);
    }

    // ------------------ C8: return >= departure ------------------
    @Test @DisplayName("C8: return date not before departure")
    void c8_returnAfterOrEqual() {
        FlightSearch fs = new FlightSearch();

        // return before dep -> invalid
        assertFalse(fs.runFlightSearch(R1, "mel", false, D1, "syd", "economy", 1, 0, 0));
        assertUnchangedNewObject(fs);

        // return == dep -> valid
        assertTrue(fs.runFlightSearch(SAME_DAY, "mel", false, SAME_DAY, "syd", "economy", 1, 0, 0));
        assertFields(fs, SAME_DAY, "mel", false, SAME_DAY, "syd", "economy", 1, 0, 0);
    }

    // ------------------ C9: class in allowed set ------------------
    @Test @DisplayName("C9: seating class allowed")
    void c9_classAllowed() {
        FlightSearch fs = new FlightSearch();

        // invalid class
        assertFalse(fs.runFlightSearch(D1, "mel", false, R1, "syd", "eco", 1, 0, 0));
        assertUnchangedNewObject(fs);

        // valid class
        assertTrue(fs.runFlightSearch(D1, "mel", false, R1, "syd", "premium economy", 1, 0, 0));
        assertFields(fs, D1, "mel", false, R1, "syd", "premium economy", 1, 0, 0);
    }

    // ------------------ C10: emergency only for economy ------------------
    @Test @DisplayName("C10: emergency only with economy")
    void c10_emergencyOnlyEconomy() {
        FlightSearch fs = new FlightSearch();

        assertFalse(fs.runFlightSearch(D1, "mel", true, R1, "syd", "business", 1, 0, 0));
        assertUnchangedNewObject(fs);

        // economy + emergency + (no children/infants) -> valid
        assertTrue(fs.runFlightSearch(D1, "mel", true, R1, "syd", "economy", 1, 0, 0));
        assertFields(fs, D1, "mel", true, R1, "syd", "economy", 1, 0, 0);
    }

    // ------------------ C11: airports allowed & not equal ------------------
    @Test @DisplayName("C11: airport codes allowed & dep != dest")
    void c11_airports() {
        FlightSearch fs = new FlightSearch();

        // invalid code
        assertFalse(fs.runFlightSearch(D1, "bom", false, R1, "pvg", "economy", 1, 0, 0));
        assertUnchangedNewObject(fs);

        // dep==dest -> invalid
        FlightSearch fs2 = new FlightSearch();
        assertFalse(fs2.runFlightSearch(D1, "mel", false, R1, "mel", "economy", 1, 0, 0));
        assertUnchangedNewObject(fs2);

        // valid pair
        FlightSearch fs3 = new FlightSearch();
        assertTrue(fs3.runFlightSearch(D1, "mel", false, R1, "pvg", "economy", 1, 0, 0));
        assertFields(fs3, D1, "mel", false, R1, "pvg", "economy", 1, 0, 0);
    }

    // ------------------ All-valid suite (>= 4 variants) ------------------
    @Test @DisplayName("ALL-VALID: several combinations")
    void allValidVariants() {
        FlightSearch fs = new FlightSearch();

        // adults only
        assertTrue(fs.runFlightSearch(D1, "mel", false, R1, "syd", "economy", 2, 0, 0));

        // adult + children (respecting 2 per adult)
        assertTrue(fs.runFlightSearch(D1, "cdg", false, R1, "lax", "economy", 2, 4, 0));

        // adult + infant (not business, not emergency)
        assertTrue(fs.runFlightSearch(D1, "del", false, R1, "pvg", "premium economy", 1, 0, 1));

        // economy emergency row (no children/infants)
        assertTrue(fs.runFlightSearch(D1, "mel", true, R1, "doh", "economy", 1, 0, 0));
    }
}
