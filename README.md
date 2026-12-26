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

The buttons on the left open and close four panels:

- Drive: the goal and the manual control.
  - Set goal: set the goal from the X and Y fields. Enter in a field does the same.
  - The six buttons move and turn the robot while they are held. A short click moves it a little.
- Path: the algorithm that looks for the path. A* searches from the beginning every time. D* Lite remembers its last
  search and looks again only at what matters after the robot has moved or the map has changed. It searches from the
  goal, so with a far goal and walls close to the robot it can take much longer than A*. The paths of both cost the
  same, but can differ.
  Another algorithm can be selected during a drive too.
  While the autopilot drives, the card of the selected one shows the length of the rest of the path and how many
  cells the last search has looked at. For D* Lite this can be 0.
  - Planned path, Explored cells: show or hide them on the map.
- Lidar: the number of sectors, the field of view and the ranges of the lidar. Type a whole number or move the slider,
  the change is applied at once. Reset to defaults brings the first values back.
- Map: the small pictures are the sample locations. Click one to load it, the chosen one is marked.
  - Trajectory: show or hide the way behind the robot (a blue line) on the map.
  - Clear trajectory: forget this way.

The rest of the window:

- Click a point on the map to set the goal there. The goal is rounded to whole units.
- `W`, `A`, `S`, `D`: move the robot forward, left, backward and right.
- Left and right arrows: turn the robot. The keys do not work while you are typing in a text field.
  If you go to a slider with Tab, the arrow keys move the slider. Click the map to turn the robot again.
- Go to goal: the autopilot drives the robot to the goal. Press Stop to stop it.
  While it drives, the map shows the planned path as a dashed orange line, even if the trajectory is hidden,
  unless Planned path is switched off. The bottom line shows how long the rest of the path is.
- Both, Map, Sensor: choose what to see. Hide menu gives all the room to it.
- The half-filled circle at the bottom left switches between the light and the dark theme.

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
   name: a room          # shown on the card, once
   start: 0 0 90         # x, y and optionally the heading in degrees counterclockwise from the Y axis, once
   wall: -10 20 10 20    # x and y of both ends, at least once
   ```

   The app shows the angle clockwise, so a heading of 90 is shown as 270°.

   The start must be at least 0.4 away from every wall, which is the radius of the robot.
   Make passages at least 2 units wide: the autopilot plans on a grid of 1x1 cells and may not find a narrower one.
   The walls can be anywhere: the map always shows all of them, in the biggest scale that fits.
   The steps of the grid and of its numbers change with the scale.

3. Add the file name to a new line in `index.txt`. The order of the lines is the order of the cards.
   The first location is selected at start.

A wrong file stops the app at start with an error that shows the file and the line.

## License

This project is licensed under the GNU General Public License v3.0. See [LICENSE](LICENSE).
