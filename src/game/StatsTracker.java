package game;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Properties;

//
// StatsTracker:
//
// Handles saving and loading gameplay statistics to a simple
// text file ("gamestats.txt").
//
// Two categories of stats are stored:
//
//   all_time.*  — the highest values ever achieved across
//                   every play session (best food, best level,
//                   most rats thrown, etc.)
//
//   last.*      — the stats from the most recently completed
//                   run (used for the StatsScreen’s left column)
//
// The Game calls recordSession() at the end of each run to
// update both sections atomically.


public class StatsTracker {

    // Path to the stats file
    private static final String FILE_PATH = "gamestats.txt";

    //  All-time stat keys
    private static final String K_AT_FOOD      = "all_time.food";
    private static final String K_AT_RATS      = "all_time.rats";
    private static final String K_AT_HEALTH    = "all_time.health";
    private static final String K_AT_LEVEL     = "all_time.level";
    private static final String K_AT_WINS      = "all_time.wins";
    private static final String K_AT_GAMES     = "all_time.games";
    private static final String K_AT_DATE      = "all_time.best_date";

    //  Last-run stat keys
    private static final String K_LAST_FOOD    = "last.food";
    private static final String K_LAST_RATS    = "last.rats";
    private static final String K_LAST_HEALTH  = "last.health";
    private static final String K_LAST_LEVEL   = "last.level";
    private static final String K_LAST_WIN     = "last.win";
    private static final String K_LAST_DATE    = "last.date";


    //  PUBLIC API — RECORD TYPES


    // Immutable snapshot of a single game session
    public record Session(
            int foodCollected,
            int isCaught,        // (unused — replaced by ThrownRat count)
            int finalHealth,
            int levelReached,
            boolean won
    ) {}

    // Immutable view of all stored statistics (all-time + last run)
    public record AllStats(
            // all-time bests
            int atFood, int atRats, int atHealth, int atLevel,
            int atWins, int atGames, String atBestDate,
            // last run
            int lastFood, int lastRats, int lastHealth, int lastLevel,
            boolean lastWon, String lastDate
    ) {}


    //  RECORD SESSION — called at the end of every run


    public static void recordSession(Session session) {

        Properties props = loadProps();

        // Increment total games played
        int totalGames = getInt(props, K_AT_GAMES, 0) + 1;

        // Increment total wins if this session was a victory
        int totalWins = getInt(props, K_AT_WINS, 0) + (session.won() ? 1 : 0);

        // Use the number of rats thrown (tracked globally by ThrownRat)
        int ratsThrown = ThrownRat.getThrowCount();

        // Determine new all-time bests
        boolean newBest = false;

        int atFood   = Math.max(getInt(props, K_AT_FOOD,   0), session.foodCollected());
        int atRats   = Math.max(getInt(props, K_AT_RATS,   0), ratsThrown);
        int atHealth = Math.max(getInt(props, K_AT_HEALTH, 0), session.finalHealth());
        int atLevel  = Math.max(getInt(props, K_AT_LEVEL,  0), session.levelReached());

        // Check if any category set a new record
        if (atFood   > getInt(props, K_AT_FOOD,   0)) newBest = true;
        if (atRats   > getInt(props, K_AT_RATS,   0)) newBest = true;
        if (atHealth > getInt(props, K_AT_HEALTH, 0)) newBest = true;
        if (atLevel  > getInt(props, K_AT_LEVEL,  0)) newBest = true;

        // Timestamp for this session
        String now = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"));

        // Only update the all-time date if a new best was achieved
        String atDate = newBest
                ? now
                : props.getProperty(K_AT_DATE, now);

        //  Write all-time bests
        props.setProperty(K_AT_FOOD,   String.valueOf(atFood));
        props.setProperty(K_AT_RATS,   String.valueOf(atRats));
        props.setProperty(K_AT_HEALTH, String.valueOf(atHealth));
        props.setProperty(K_AT_LEVEL,  String.valueOf(atLevel));
        props.setProperty(K_AT_WINS,   String.valueOf(totalWins));
        props.setProperty(K_AT_GAMES,  String.valueOf(totalGames));
        props.setProperty(K_AT_DATE,   atDate);

        //  Write last-run stats
        props.setProperty(K_LAST_FOOD,   String.valueOf(session.foodCollected()));
        props.setProperty(K_LAST_RATS,   String.valueOf(ratsThrown));
        props.setProperty(K_LAST_HEALTH, String.valueOf(session.finalHealth()));
        props.setProperty(K_LAST_LEVEL,  String.valueOf(session.levelReached()));
        props.setProperty(K_LAST_WIN,    String.valueOf(session.won()));
        props.setProperty(K_LAST_DATE,   now);

        // Save everything back to disk
        saveProps(props);

        System.out.println("[Stats] Session recorded → " + FILE_PATH);
    }


    //  READ STATS — returns all-time + last-run values


    public static AllStats load() {
        Properties props = loadProps();

        return new AllStats(
                // all-time
                getInt(props, K_AT_FOOD,   0),
                getInt(props, K_AT_RATS,   0),
                getInt(props, K_AT_HEALTH, 0),
                getInt(props, K_AT_LEVEL,  0),
                getInt(props, K_AT_WINS,   0),
                getInt(props, K_AT_GAMES,  0),
                props.getProperty(K_AT_DATE, "—"),

                // last run
                getInt(props, K_LAST_FOOD,   0),
                getInt(props, K_LAST_RATS,   0),
                getInt(props, K_LAST_HEALTH, 0),
                getInt(props, K_LAST_LEVEL,  0),
                Boolean.parseBoolean(props.getProperty(K_LAST_WIN, "false")),
                props.getProperty(K_LAST_DATE, "—")
        );
    }


    //  INTERNAL HELPERS


    // Loads properties from disk (creates empty set if file missing)
    private static Properties loadProps() {
        Properties props = new Properties();
        File f = new File(FILE_PATH);

        if (f.exists()) {
            try (InputStream is = new FileInputStream(f)) {
                props.load(is);
            } catch (IOException ex) {
                System.err.println("[Stats] Could not read " + FILE_PATH + ": " + ex.getMessage());
            }
        }

        return props;
    }

    // Saves properties back to disk
    private static void saveProps(Properties props) {
        try (OutputStream os = new FileOutputStream(FILE_PATH)) {
            props.store(os, "Cat Kingdom Requiem — Game Statistics");
        } catch (IOException ex) {
            System.err.println("[Stats] Could not write " + FILE_PATH + ": " + ex.getMessage());
        }
    }

    // Safely parses an integer from the properties file
    private static int getInt(Properties props, String key, int defaultVal) {
        try {
            String v = props.getProperty(key);
            return (v == null) ? defaultVal : Integer.parseInt(v.trim());
        } catch (NumberFormatException e) {
            return defaultVal;
        }
    }
}
