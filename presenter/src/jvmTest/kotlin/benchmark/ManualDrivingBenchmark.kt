package benchmark

import model.sealedClass.Movements.MoveBackward
import model.sealedClass.Movements.MoveForward
import model.sealedClass.Movements.MoveLeft
import model.sealedClass.Movements.MoveRight
import model.sealedClass.Movements.RotateClockwise
import model.sealedClass.Movements.RotateCounterclockwise
import org.junit.Test

class ManualDrivingBenchmark {
    // Ten commands that bring the robot back to where it started.
    private val block = listOf(
        MoveForward, MoveForward, RotateCounterclockwise, RotateCounterclockwise, RotateClockwise,
        RotateClockwise, MoveBackward, MoveBackward, MoveLeft, MoveRight,
    )

    @Test
    fun manualDriving() = App().use { app ->
        val driver = Driver(app)
        driver.setup()
        report("manual.coroutines.afterSetup", coroutines())
        val commands = List(20) { block }.flatten()
        commands.chunked(50).forEachIndexed { index, chunk ->
            val name = "manual.commands${index * 50 + 1}-${index * 50 + 50}"
            val scans = Calls.scans.get()
            val walls = Calls.wallQueries.get()
            val uiRays = Calls.uiRayBuilds.get()
            val frames = Calls.frames
            val allocated = allocatedBytes()
            val cpu = cpuNanos()
            val latencies = chunk.map {
                driver.move(it)
                app.settle()
            }.sorted()
            report("$name.scansPerCommand", (Calls.scans.get() - scans) / 50.0)
            report("$name.wallQueriesPerCommand", (Calls.wallQueries.get() - walls) / 50.0)
            report("$name.uiRayBuildsPerCommand", (Calls.uiRayBuilds.get() - uiRays) / 50.0)
            report("$name.framesPerCommand", (Calls.frames - frames) / 50.0)
            report("$name.latencyMedianMs", latencies[25] / 1e6)
            report("$name.latencyP95Ms", latencies[47] / 1e6)
            report("$name.allocatedMBPerCommand", (allocatedBytes() - allocated) / 50.0 / 1e6)
            report("$name.cpuMsPerCommand", (cpuNanos() - cpu) / 50.0 / 1e6)
            report("$name.coroutines", coroutines())
        }
        report("manual.heapAfter200CommandsMB", usedHeapAfterGc() / 1e6)

        val scans = Calls.scans.get()
        val frames = Calls.frames
        val cpu = cpuNanos()
        val allocated = allocatedBytes()
        val end = System.nanoTime() + 5_000_000_000
        while (System.nanoTime() < end) {
            app.pump()
            Thread.sleep(16)
        }
        report("idle5s.scans", Calls.scans.get() - scans)
        report("idle5s.frames", Calls.frames - frames)
        report("idle5s.cpuMs", (cpuNanos() - cpu) / 1e6)
        report("idle5s.allocatedMB", (allocatedBytes() - allocated) / 1e6)
    }
}
