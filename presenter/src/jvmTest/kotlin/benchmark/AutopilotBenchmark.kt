package benchmark

import org.junit.Test

class AutopilotBenchmark {
    @Test
    fun autopilot() = App().use { app ->
        val driver = Driver(app)
        driver.setup()
        val scans = Calls.scans.get()
        val walls = Calls.wallQueries.get()
        val frames = Calls.frames
        val searches = Calls.pathSearches.get()
        val allocated = allocatedBytes()
        val cpu = cpuNanos()
        val start = System.nanoTime()
        driver.startAutopilot(-15, 0)
        app.settle()
        while (driver.isAutopilotRunning() && System.nanoTime() - start < TIMEOUT_NS) {
            app.pump()
            Thread.sleep(1)
        }
        val seconds = (System.nanoTime() - start) / 1e9
        val position = driver.position()
        val reached =
            position != null &&
                position.currentCoordinates.getDistance(model.Point(-15, 0)) <= 1 + util.COORDINATE_TOLERANCE
        report("autopilot.reachedGoal", if (reached) 1 else 0)
        report("autopilot.seconds", seconds)
        report("autopilot.pathSearches", Calls.pathSearches.get() - searches)
        report("autopilot.scans", Calls.scans.get() - scans)
        report("autopilot.wallQueries", Calls.wallQueries.get() - walls)
        report("autopilot.frames", Calls.frames - frames)
        report("autopilot.allocatedMB", (allocatedBytes() - allocated) / 1e6)
        report("autopilot.cpuMs", (cpuNanos() - cpu) / 1e6)
        report("autopilot.coroutines", coroutines())
    }

    private companion object {
        const val TIMEOUT_NS = 90_000_000_000L
    }
}
