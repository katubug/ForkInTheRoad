package net.shiroha233.roadweaver.progress;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;

// logs initial generation progress, otherwise a dedicated server just looks frozen
public final class InitialGenerationProgressLogger {
    private static final Logger LOGGER = LoggerFactory.getLogger("roadweaver");
    private static final long INTERVAL_MS = 10_000L;
    private static Thread reporter;

    private InitialGenerationProgressLogger() {}

    public static synchronized void start(boolean dedicated) {
        stopReporter();
        LOGGER.warn("Planning the initial roads, this can take 5-10 minutes. The server is not frozen, please don't stop it.{}",
                dedicated ? " Players can't join until it's done." : "");
        Thread owner = Thread.currentThread();
        reporter = new Thread(() -> run(owner), "RW-InitialProgress");
        reporter.setDaemon(true);
        reporter.start();
    }

    public static synchronized void finish() {
        if (reporter == null) return;
        stopReporter();
        LOGGER.info("Initial roads finished in {}", elapsed(InitialGenerationProgressTracker.snapshot(false)));
    }

    private static void stopReporter() {
        if (reporter != null) reporter.interrupt();
        reporter = null;
    }

    private static void run(Thread owner) {
        try {
            // owner dies if generation crashed, don't keep logging
            while (true) {
                Thread.sleep(INTERVAL_MS);
                if (!owner.isAlive()) return;
                LOGGER.info(describe(InitialGenerationProgressTracker.snapshot(true)));
            }
        } catch (InterruptedException done) {
            // finished
        }
    }

    static String describe(InitialGenerationProgressSnapshot s) {
        String stage = s.stage().name().toLowerCase(Locale.ROOT).replace('_', ' ');
        // these two have no real stage percent
        boolean counted = s.stage() != InitialGenerationStage.PLANNING
                && s.stage() != InitialGenerationStage.POST_PROCESSING;
        return "Initial roads: " + s.overallPercent() + "% overall, " + stage
                + (counted ? " " + s.stagePercent() + "%" : "") + ", " + elapsed(s) + " elapsed";
    }

    private static String elapsed(InitialGenerationProgressSnapshot s) {
        long seconds = s.elapsedMillis() / 1000L;
        return seconds / 60 + "m" + seconds % 60 + "s";
    }
}
