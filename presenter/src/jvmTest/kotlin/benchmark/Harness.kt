package benchmark

import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.unit.Density
import com.sun.management.OperatingSystemMXBean
import com.sun.management.ThreadMXBean
import di.dataModule
import di.domainModule
import di.presenterModule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.debug.DebugProbes
import model.LidarConfiguration
import model.Point
import model.Position
import model.Ray
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.koinApplication
import org.koin.dsl.module
import repository.CurrentPositionRepository
import repository.LidarDataRepository
import repository.ObstaclesRepository
import repository.PathRepository
import ui.MainWindow
import useCase.GetUiRaysUseCase
import useCase.ScanUseCase
import java.io.File
import java.lang.management.ManagementFactory
import java.util.concurrent.atomic.AtomicLong

/** Calls of the expensive operations. The same counters work before and after the rewrite. */
object Calls {
    val scans = AtomicLong()
    val wallQueries = AtomicLong()
    val uiRayBuilds = AtomicLong()
    val pathSearches = AtomicLong()
    var frames = 0L
    fun total() = scans.get() + wallQueries.get() + uiRayBuilds.get() + pathSearches.get() + frames
}

private class CountingScan(private val scan: ScanUseCase) : ScanUseCase {
    override suspend fun execute() {
        Calls.scans.incrementAndGet()
        scan.execute()
    }
}

private class CountingWalls(private val walls: ObstaclesRepository) : ObstaclesRepository by walls {
    override fun getLinesWithinPoints(firstPoint: Point, secondPoint: Point) =
        walls.getLinesWithinPoints(firstPoint, secondPoint).also { Calls.wallQueries.incrementAndGet() }
}

private class CountingUiRays(private val uiRays: GetUiRaysUseCase) : GetUiRaysUseCase {
    override fun execute(configuration: LidarConfiguration): List<Ray> {
        Calls.uiRayBuilds.incrementAndGet()
        return uiRays.execute(configuration)
    }
}

private class CountingPath(private val path: PathRepository) : PathRepository by path {
    override suspend fun getPath(start: Position, goal: Point, isReachable: (Point) -> Boolean): List<Point> {
        Calls.pathSearches.incrementAndGet()
        return path.getPath(start, goal, isReachable)
    }
}

/** The real window rendered off screen, driven by the same code path as on screen. */
class App : AutoCloseable {
    private val scene: ImageComposeScene

    init {
        if (probes) {
            @OptIn(ExperimentalCoroutinesApi::class)
            DebugProbes.enableCreationStackTraces = false
            @OptIn(ExperimentalCoroutinesApi::class)
            DebugProbes.install()
        }
        val data = koinApplication { modules(dataModule(), domainModule()) }.koin
        startKoin {
            allowOverride(true)
            modules(
                dataModule(),
                domainModule(),
                presenterModule(),
                module {
                    // The wall query inside a scan is not counted, as in the older results
                    single<ScanUseCase> { CountingScan(data.get()) }
                    single<LidarDataRepository> { data.get<LidarDataRepository>() }
                    single<CurrentPositionRepository> { data.get<CurrentPositionRepository>() }
                    single<ObstaclesRepository> { CountingWalls(data.get()) }
                    single<GetUiRaysUseCase> { CountingUiRays(data.get()) }
                    single<PathRepository> { CountingPath(data.get()) }
                    single<repository.GoalPointRepository> { data.get<repository.GoalPointRepository>() }
                },
            )
        }
        scene = ImageComposeScene(1920, 700, Density(1f)) {
            org.koin.java.KoinJavaComponent.get<MainWindow>(MainWindow::class.java).start()
        }
        pump()
    }

    /** Renders one frame if the UI asked for it. */
    fun pump() {
        Snapshot.sendApplyNotifications()
        if (scene.hasInvalidations()) {
            scene.render(System.nanoTime()).close()
            Calls.frames++
        }
    }

    /** Waits until nothing happens for [QUIET_MS]; returns nanoseconds until the last activity. */
    fun settle(): Long {
        val start = System.nanoTime()
        var last = start
        var seen = Calls.total()
        while (System.nanoTime() - last < QUIET_MS * 1_000_000 && System.nanoTime() - start < 3_000_000_000) {
            pump()
            val now = Calls.total()
            if (now != seen) {
                seen = now
                last = System.nanoTime()
            }
            Thread.sleep(1)
        }
        return last - start
    }

    override fun close() {
        scene.close()
        stopKoin()
    }
}

private const val QUIET_MS = 30L

val probes = System.getProperty("benchmark.probes").toBoolean()

@OptIn(ExperimentalCoroutinesApi::class)
fun coroutines(): Int = if (probes) DebugProbes.dumpCoroutinesInfo().size else -1

private val threads = ManagementFactory.getThreadMXBean() as ThreadMXBean
private val os = ManagementFactory.getOperatingSystemMXBean() as OperatingSystemMXBean

fun allocatedBytes() = threads.totalThreadAllocatedBytes
fun cpuNanos() = os.processCpuTime

fun usedHeapAfterGc(): Long {
    repeat(3) {
        System.gc()
        Thread.sleep(50)
    }
    return Runtime.getRuntime().let { it.totalMemory() - it.freeMemory() }
}

/** In a probes run only coroutine counts are recorded: the probes distort time and memory. */
fun report(name: String, value: Number) {
    if (probes != name.contains("coroutines")) return
    File(System.getProperty("benchmark.out")).apply { parentFile.mkdirs() }.appendText("$name=$value\n")
    println("$name=$value")
}
