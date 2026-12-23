<p align="center"><img src="shared/art/SupersonicCone_Icon.png" alt="Supersonic Cone application icon" width="200"></p>

# Supersonic Cone

Computes the properties of a semi-infinite cone in supersonic flow. Type any two of the free-stream Mach number, the cone half-angle and the shock wave angle, and everything else is calculated by integrating the Taylor-Maccoll equation (Anderson, *Modern Compressible Flow*, 1990).

<p align="center"><img src="shared/resources/help/images/diagram.png" alt="A cone and its conical shock wave" width="451"></p>

This repository holds two versions of the program:

| Folder    | What                               | Build with |
|-----------|------------------------------------|------------|
| `java/`   | The original Java/Swing application | Ant (`build.xml`) or NetBeans |
| `swift/`  | The SwiftUI port for macOS 14 and iOS 17 or later | Xcode (`swift/Supersonic Cone Project/Supersonic Cone.xcodeproj`) |
| `shared/` | Files both use: help pages, diagram and art | — |

Both builds copy `shared/resources` into the app, so edit the help pages there once.

History before the move to Git comes from the Subversion repository; each of those commits ends with an `SVN-Revision:` line, and the `rel_*` tags mark the old releases.

## Java

```
cd java
ant install        # builds jars/SupersonicCone.jar and dist/Supersonic Cone (Java).app
ant test           # JUnit 5 tests
```

The `.app` bundles a JRE copied from `../../MyJavaLib/universal_jre-main`. The JRE is not part of the repository or the source release, so put a Java 11 runtime at `universal_jre-main/universal-11.jre` there before building the application (`ant jar` and `ant test` do not need it).

## Swift

Open the Xcode project and run. The code is in the `swift/ParamTools` Swift package; `swift test` in that folder runs its tests.

## License

GNU General Public License, version 3 or later (see `LICENSE`). The `jahuwaldt` library in `java/src/jahuwaldt` is under the GNU Lesser General Public License; see `java/Licenses`.
