# Lidar

A 2D lidar simulator. The robot measures distances to walls with a lidar, builds a map of what it has seen,
and an autopilot plans a way to the goal.

![Screenshot](docs/screenshot.png)

## Requirements

- JDK 21. The build uses a Java 21 toolchain.
- The Gradle wrapper is included, so Gradle does not need to be installed.

## How to run

Run these commands from the root of the repository:

```sh
./gradlew run                  # start the app
./gradlew createDistributable  # build an app image for your system
```

## Controls

- `W`, `A`, `S`, `D`: move the robot forward, left, backward and right.
- Left and right arrows: turn the robot.
- Start move: the autopilot drives the robot to the goal. Press it again to stop.
  While it drives, the map shows the planned path as a yellow line, even if the trajectory (blue) is hidden.
- Set goal by coordinate: set the goal from the x and y fields.
- Show trajectory, Hide trajectory, Clear trajectory: control the trajectory shown on the map.
- Set `<name>` location: load one of the sample locations.

## Modules

- `core`: basic geometry (points, lines, rays), math helpers and constants. It has no dependencies.
- `domain`: the robot, the lidar scan, collision detection, steering and the simulation loop, with use cases.
- `data`: the sample locations, the path search and the repositories that keep the state. It depends on `core` and `domain`.
- `presenter`: the Compose Desktop window and the view model. It depends on `core` and `domain`.
- The root project (`src/`): the entry point (`Main.kt`) and the window size rules. It depends on all modules.

## Tests and style check

```sh
./gradlew jvmTest       # run the tests of all modules
./gradlew ktlintCheck   # check the code style
```

The UI tests need a display. On a machine without one, run them with a virtual display, as the CI does
(`xvfb-run ./gradlew ktlintCheck jvmTest`). CI runs these two tasks on every pull request.

`./gradlew ktlintFormat` fixes the style problems that can be fixed automatically.

## Benchmarks

See [benchmarks/README.md](benchmarks/README.md) for how to measure performance.

## Adding a location

1. Create a text file in `data/src/jvmMain/resources/locations/`, for example `fifth.txt`.
2. Write the location in this format. Each line is `key: value`, and `#` starts a comment:

   ```
   name: a room          # shown on the button, once
   start: 0 0 90         # x, y and optionally the heading in degrees counterclockwise from the Y axis, once
   wall: -10 20 10 20    # x and y of both ends, at least once
   ```

   The app shows the angle clockwise, so a heading of 90 is shown as 270°.

   The start must be at least 0.4 away from every wall, which is the radius of the robot.
   Make passages at least 2 units wide: the autopilot plans on a grid of 1x1 cells and may not find a narrower one.
   Build the walls around (0, 0): it is the middle of the map, which shows at least 50 units to each side,
   and more if the walls go further.

3. Add the file name to a new line in `index.txt`. The order of the lines is the order of the buttons.
   The first location is selected at start.

A wrong file stops the app at start with an error that shows the file and the line.

## License

This project is licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE).
