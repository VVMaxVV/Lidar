package factory

import model.Location

private const val DIRECTORY = "/locations/"
private const val INDEX = "index.txt"

/**
 * Reads the locations listed in the index file, one file name per line, in the order of the list.
 *
 * @param read the text of a file of the locations directory, or null if there is no such file
 */
internal fun loadLocations(read: (String) -> String? = ::readResource): List<Location> {
    val index = requireNotNull(read(INDEX)) { "$INDEX is not found" }
    val locations = meaningfulLines(index).map { (number, file) ->
        val text = requireNotNull(read(file)) { "$INDEX:$number: $file is not found" }
        parseLocation(file, text)
    }
    require(locations.isNotEmpty()) { "$INDEX: no locations are listed" }
    val repeated = locations.groupBy { it.name }.filterValues { it.size > 1 }.keys
    require(repeated.isEmpty()) { "$INDEX: several locations are named ${repeated.joinToString()}" }
    return locations
}

private object Resources

// Works both with a directory of classes and inside a jar.
private fun readResource(file: String): String? =
    Resources::class.java.getResourceAsStream(DIRECTORY + file)?.use { it.readBytes().decodeToString() }
