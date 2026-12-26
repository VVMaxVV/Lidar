package viewModel

import model.LidarConfiguration

/** What the user has set, always possible values. The ranges are in meters, the field of view in degrees. */
internal data class LidarSettings(
    val sectors: Int = 16,
    val fov: Int = 48,
    val visible: Int = 45,
    val measured: Int = 50,
) {
    init {
        LidarParameter.entries.forEach { require(it.of(this) in it.range) { "Wrong ${it.title}: $this" } }
    }

    /** What the lidar measures with. The visible range only cuts the picture. */
    val configuration get() = LidarConfiguration(sectors, fov.toDouble(), measured.toDouble())
}

/** One of the [LidarSettings] with the values that it can have. A slider goes through them in steps. */
internal enum class LidarParameter(
    val title: String,
    val unit: String,
    val range: IntRange,
    val step: Int,
    val of: (LidarSettings) -> Int,
    private val change: LidarSettings.(Int) -> LidarSettings,
) {
    SECTORS("Sectors", "", 1..32, 1, { it.sectors }, { copy(sectors = it) }),
    FOV("Field of view", "°", 16..160, 16, { it.fov }, { copy(fov = it) }),
    VISIBLE("Visible range", "m", 1..150, 1, { it.visible }, { copy(visible = it) }),
    MEASURED("Measured range", "m", 1..150, 1, { it.measured }, { copy(measured = it) }),
    ;

    /** The nearest possible value is set if [value] is out of the range. */
    fun set(settings: LidarSettings, value: Int) = settings.change(value.coerceIn(range))

    /** A value between two steps goes to the next one in this direction. */
    fun stepUp(settings: LidarSettings) = set(settings, onStep((of(settings) - range.first) / step + 1))

    fun stepDown(settings: LidarSettings) = set(settings, onStep((of(settings) - range.first - 1).floorDiv(step)))

    private fun onStep(index: Int) = range.first + index * step
}
