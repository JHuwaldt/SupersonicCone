# CLAUDE.md

Guidance for Claude Code (claude.ai/code) in this repository.

## Purpose

Supersonic Cone computes flow properties for a semi-infinite cone in supersonic flow. `java/` is the original Swing app (Java 11, Ant or NetBeans), `swift/` the SwiftUI port for macOS and iOS, and `shared/` the help pages and art both use.

## Build and test

Use a clean environment if the shell sets `LD`, `CC` or `CXX` (conda does); they break the builds.

```bash
cd java
env -u LD -u CC -u CXX ant test      # JUnit 5 tests in java/test
env -u LD -u CC -u CXX ant install   # jars/ and dist/Supersonic Cone (Java).app
```

```bash
cd swift/ParamTools
env -i HOME=$HOME PATH=/usr/bin:/bin:/usr/sbin:/sbin swift test
```

`java/buildDistributions.sh` (run after `ant install`; the source archive comes from `git archive HEAD`, so commit first) and `swift/buildRelease.sh` make the release files.

## Layout

- `java/src/ConeParams.java` declares the 11 parameters; the `*Method.java` classes are their formulas and verifiers. The solver is `jahuwaldt/aero/ConicalShock.java`.
- `swift/ParamTools/Sources/Cone` is a line-by-line port of those (`ConicalShock`, `ConeDatabase`); `ConeUI` is the window. A change to the solver, a parameter or a verifier must be made in both versions.
- `ConeTests` compares Swift results with values printed by the Java solver (`JavaReferenceData.swift`), so a change that alters results needs those regenerated from Java.
- `Sources/ParamTools`, `Sources/ParamToolsUI` and their tests are identical copies of those in Atmos76 and Wing Geometry. Keep them free of app-specific names and sync them with the `synch-swift-paramtools` skill.
- `java/src/jahuwaldt` comes from the jahuwaldt-java-lib repository; sync it with the `synch-java-lib` skill.

## Help pages

`shared/resources/help/` has one HTML page per parameter, named after its label with `/` replaced by `_`. The equation PNGs in `images/` store their LaTeX source in the `LaTeXEquation`, `LaTeXPreamble`, `LaTeXPostamble` and `LaTexDviPngOptions` text chunks.

## Diagrams

The window's diagram is drawn from the current angles. `java/src/ConeDrawing.java` holds its geometry and label placement and `ConeDiagram.java` paints it; `ConeDrawing.swift` and `ConeDiagram.swift` in `ConeUI` are ports. A change to the geometry must be made in both, and `ConeTests/JavaDrawingData.swift` (line ends and label positions printed by the Java) updated to match.

The help pages use a fixed picture, `help/images/diagram.png` (902x320, shown at 451 wide), rendered from `shared/art/Cone Diagram.svg`. It is in the `help` folder because the Java version extracts only that folder.
