package factory

import androidx.compose.ui.geometry.Offset
import model.Point
import model.Position
import model.Ray
import model.RayTracingConfiguration
import model.TiltAngle
import util.div
import util.getX
import util.getY
import util.plus

internal class RaysFactory {
    fun get(
        rayTracingConfiguration: RayTracingConfiguration,
        currentPosition: Position = Position(Point(), TiltAngle()),
    ): List<Ray> {
        val raysList = mutableListOf<Ray>()
        // A single ray has no neighbours to space it from, so it looks straight ahead.
        val isSingleRay = rayTracingConfiguration.numbersOfRay == 1
        val startDestinationDegree =
            if (isSingleRay) 0f else rayTracingConfiguration.horizontalFov / 2
        val degreeDivision =
            if (isSingleRay) {
                0f
            } else {
                rayTracingConfiguration.horizontalFov / (rayTracingConfiguration.numbersOfRay - 1)
            }
        for (rayNumber in 0 until rayTracingConfiguration.numbersOfRay) {
            raysList.add(
                Ray(
                    start = Offset(
                        currentPosition.currentCoordinates.x.toFloat(),
                        currentPosition.currentCoordinates.y.toFloat(),
                    ),
                    end = Offset(
                        getX(
                            rayTracingConfiguration.maxLength,
                            (90 - startDestinationDegree + currentPosition.currentTiltAngle.getAngleOnXPlane) +
                                degreeDivision * rayNumber,
                            currentPosition.currentCoordinates.x,
                        ),
                        getY(
                            rayTracingConfiguration.maxLength,
                            (90 - startDestinationDegree + currentPosition.currentTiltAngle.getAngleOnXPlane) +
                                degreeDivision * rayNumber,
                            currentPosition.currentCoordinates.y,
                        ),
                    ),
                ),
            )
        }
        return raysList
    }
}
