package flight;

import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.Set;

/**
 * Simple, readable implementation.
 * Rules:
 * - Validate everything first.
 * - If ANY rule fails -> do NOT change fields, return false.
 * - If ALL rules pass -> set fields from parameters, return true.
 *
 * All string inputs must be lowercase per spec.
 */
public class FlightSearch {

    // ---------- stored attributes ----------
    private String  departureDate;
    private String  departureAirportCode;
    private boolean emergencyRowSeating;
    private String  returnDate;
    private String  destinationAirportCode;
    private String  seatingClass;
    private int     adultPassengerCount;
    private int     childPassengerCount;
    private int     infantPassengerCount;

    // ---------- getters (tests will check these) ----------
    public String  getDepartureDate()          { return departureDate; }
    public String  getDepartureAirportCode()   { return departureAirportCode; }
    public boolean isEmergencyRowSeating()     { return emergencyRowSeating; }
    public String  getReturnDate()             { return returnDate; }
    public String  getDestinationAirportCode() { return destinationAirportCode; }
    public String  getSeatingClass()           { return seatingClass; }
    public int     getAdultPassengerCount()    { return adultPassengerCount; }
    public int     getChildPassengerCount()    { return childPassengerCount; }
    public int     getInfantPassengerCount()   { return infantPassengerCount; }

    // ---------- constants ----------
    private static final Set<String> ALLOWED_AIRPORTS = Set.of(
            "syd","mel","lax","cdg","del","pvg","doh"
    );

    private static final Set<String> ALLOWED_CLASSES = Set.of(
            "economy","premium economy","business","first"
    );

    private static final DateTimeFormatter FMT = DateTimeFormatter
            .ofPattern("dd/MM/uuuu")
            .withResolverStyle(ResolverStyle.STRICT);

    private static final ZoneId MELBOURNE = ZoneId.of("Australia/Melbourne");

    /**
     * Validate inputs; only set fields when every rule passes.
     */
    public boolean runFlightSearch(
            String departureDate,    String departureAirportCode,   boolean emergencyRowSeating,
            String returnDate,       String destinationAirportCode, String seatingClass,
            int adultPassengerCount, int childPassengerCount,       int infantPassengerCount) {

        // -------------- VALIDATE IN SIMPLE ORDER ----------------

        // C11: airports set + not equal
        if (!validateAirports(departureAirportCode, destinationAirportCode)) return false;

        // C9: seating class allowed
        if (!ALLOWED_CLASSES.contains(seatingClass)) return false;

        // C1, C4, C5: passenger totals and ratios
        if (!validatePassengerCounts(adultPassengerCount, childPassengerCount, infantPassengerCount)) return false;

        // C2, C3, C10: emergency + class + child/infant restrictions
        if (!validateEmergencyRules(emergencyRowSeating, seatingClass, childPassengerCount, infantPassengerCount)) return false;

        // C7: strict date parsing; C6: dep not in past; C8: return >= dep
        LocalDate dep, ret;
        try {
            dep = LocalDate.parse(departureDate, FMT);
            ret = LocalDate.parse(returnDate, FMT);
        } catch (Exception e) {
            return false; // bad date format or impossible date (strict fail)
        }
        if (!validateDateOrderAndPast(dep, ret)) return false;

        // -------------- IF WE REACH HERE: EVERYTHING IS VALID ----------------
        // Initialize attributes now (only on success)
        this.departureDate          = departureDate;
        this.departureAirportCode   = departureAirportCode;
        this.emergencyRowSeating    = emergencyRowSeating;
        this.returnDate             = returnDate;
        this.destinationAirportCode = destinationAirportCode;
        this.seatingClass           = seatingClass;
        this.adultPassengerCount    = adultPassengerCount;
        this.childPassengerCount    = childPassengerCount;
        this.infantPassengerCount   = infantPassengerCount;

        return true;
    }

    // -------------------- helpers (small, readable) --------------------

    // C11
    private boolean validateAirports(String dep, String dest) {
        if (dep == null || dest == null) return false;
        if (!ALLOWED_AIRPORTS.contains(dep))  return false;
        if (!ALLOWED_AIRPORTS.contains(dest)) return false;
        if (dep.equals(dest)) return false;
        return true;
    }

    // C1 (total 1..9), C4 (children ≤ 2*adults), C5 (infants ≤ adults)
    private boolean validatePassengerCounts(int a, int c, int i) {
        if (a < 0 || c < 0 || i < 0) return false;
        int total = a + c + i;
        if (total < 1 || total > 9) return false;      // C1
        if (c > 2 * a) return false;                   // C4
        if (i > a) return false;                       // C5
        return true;
    }

    // C2 (no children in emergency or first),
    // C3 (no infants in emergency or business),
    // C10 (emergency only for economy)
    private boolean validateEmergencyRules(boolean emergency, String seatClass, int children, int infants) {
        if (emergency) {
            // Only economy can be emergency
            if (!"economy".equals(seatClass)) return false;      // C10
            // No children/infants in emergency
            if (children > 0) return false;                      // C2 part
            if (infants  > 0) return false;                      // C3 part
        }
        // Even without emergency: children cannot be in first, infants cannot be in business
        if (children > 0 && "first".equals(seatClass))   return false; // C2 part
        if (infants  > 0 && "business".equals(seatClass)) return false; // C3 part
        return true;
    }

    // C6 departure not in past (Melbourne today allowed); C8 return >= departure
    private boolean validateDateOrderAndPast(LocalDate dep, LocalDate ret) {
        LocalDate todayMel = LocalDate.now(MELBOURNE);
        if (dep.isBefore(todayMel)) return false;  // C6
        if (ret.isBefore(dep)) return false;       // C8
        return true;
    }
}
