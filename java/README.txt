README for:  Supersonic Cone
Written by:  Joseph A. Huwaldt <jhuwaldt@mac.com>
Version:  2.0.0
Date:  December 23, 2026
Web site:  https://github.com/JHuwaldt/SupersonicCone


Supersonic Cone computes the properties of a cone moving through air (or another gas) at supersonic speeds.  Simply type in any two of the free-stream Mach number, the cone half-angle and the conical shock wave angle, and all the other properties will be calculated automatically.  The ratio of specific heats of the gas starts at 1.4 (air) and can be changed.  Press the "?" button next to a parameter for the equations used to calculate it.

The program numerically integrates the Taylor-Maccoll ordinary differential equation for supersonic flow past a semi-infinite cone, as described in:  Anderson, J., "Modern Compressible Flow with Historical Perspective", McGraw-Hill Publishing Co., 1990, pg. 301.  A 1D root solver is used to back-solve for the input parameters of the Taylor-Maccoll equation.

There are two versions of this program:  a native macOS application written in Swift ("Supersonic Cone") and a Java application that runs on macOS, Windows, Linux and other systems ("Supersonic Cone (Java)").  Both do the same calculations.

Installation Instructions:

macOS, Swift version:
Download SupersonicCone_#.#.#_MacOS.dmg, mount it by double-clicking on it, and drag the Supersonic Cone icon to a convenient location on your hard drive (usually the "Applications" folder).  This version requires macOS 14 or later.  No additional software is required.

macOS, Java version:
Download SupersonicCone_Java_#.#.#_MacOS.dmg, mount it, and drag the Supersonic Cone (Java) icon to a convenient location on your hard drive.  This version has a Java 11-compatible runtime bundled with it (you do not need to have Java installed) and should work on macOS 14.5 and later.

On macOS, the security settings will prevent you from being able to run these programs since they were downloaded from the internet and do not have an Apple Developer ID signature (I am not an "identified developer").  After trying to run one for the first time and dismissing the warnings, you will need to do the following:

1) Open System Settings
2) Open Privacy & Security
3) Scroll down to "Security"
4) Find a message saying that Supersonic Cone (or Supersonic Cone (Java)) was prevented from running because it is from an unknown developer and click the "Open Anyway" button.

You should be able to run Supersonic Cone from then on.

Alternatively, you can remove the quarantine flag that macOS puts on downloaded files, using the Terminal.  Copy the application to its final location first, then open Terminal and run the command for the version you installed (adjust the path if you put the application somewhere other than "Applications"):

    xattr -dr com.apple.quarantine "/Applications/Supersonic Cone.app"
    xattr -dr com.apple.quarantine "/Applications/Supersonic Cone (Java).app"

After that the application should start with a double-click.  You can also drag the application icon onto the Terminal window after typing "xattr -dr com.apple.quarantine " (with a trailing space) to fill in the path.


Windows:
You will first have to make sure that you have a Java 11 or later Java Runtime Environment (JRE) installed on your computer.  If you do not, you can get it from https://www.java.com, or get an open-source version from https://www.azul.com.

You should have received this application as a ZIP archive file (SupersonicCone_#.#.#_Windows.zip).  Uncompress this archive.  It contains a double-clickable JAR file named SupersonicCone.jar, this readme file and some license information.

To install this program, simply drag the SupersonicCone.jar icon to a convenient location on your hard drive and double-click on it to start it.  It should work from anywhere.


Linux (and many flavors of UNIX):
You will first have to make sure that you have a Java 11 or later JRE installed on your computer and on your search path.  If you do not, you can get it from https://www.java.com, or get an open-source version from https://www.azul.com.

You should have received this application as a compressed archive file (SupersonicCone_#.#.#_Linux_and_Others.tgz).  After decompressing this file using "tar -xvzf SupersonicCone_#.#.#_Linux_and_Others.tgz", you will get a file named SupersonicCone.jar, this readme file and some license information.  This is a "double-clickable" jar file, or you can run it from the command line using:

java -jar SupersonicCone.jar

You may want to create a shell script to do this for you.


Revision History:
Version: 2.0.0 23-DEC-2026
* Added a new native macOS version written in Swift.  The Java version is now named "Supersonic Cone (Java)" on macOS.
* Added a help page, with equations, for every parameter.
* Fixed a bug where cone and shock angles with a perfectly good solution were rejected, mostly above Mach 6 and for ratios of specific heats other than 1.4.
* Fixed a small loss of accuracy in the shock angle at small cone angles.
* Fixed a bug where the surface pressure and density ratios could be wrong for a cone angle of zero.
* A cone that is too blunt now says that the shock is detached and gives the largest cone angle for that Mach number.
* Shock angles of 0 or less and cone angles of 90 degrees or more are now rejected.
* Clear All now returns the ratio of specific heats to 1.4.
* The diagram now shows the cone and shock angles to scale.
* Redrew the diagram and the parameter symbols so that they are sharp on high-resolution displays.
* Removed the Open and Save menu items, which never did anything.
* Changed the license to the GNU General Public License version 3 or later.

Version: 1.2.5c 26-NOV-2026
* Fixed an issue with running on macOS 27.2. Other OS versions are unchanged.

Version: 1.2.5b 05-FEB-2025
* Fixed an issue with running on macOS 15.1. Other OS versions are unchanged.

Version: 1.2.5 12-NOV-2024
* Fixed an error in the calculation of the static density ratio on the surface of the cone.

Version: 1.2.4 20-DEC-2023
* Removed the seriously out-of-date MRJAdapter and Bare Bones Browser Launch libraries and replaced them with the now standard java.awt.Desktop class.
* Modified macOS application bundle to work better on modern versions of macOS.
* The macOS version has a Java 11-compatible JRE bundled with the application (you do not need to have Java installed to run this version).
* Other minor code improvements.

Version: 1.2.3 10-OCT-2020
* Fixed a bug with an underlying library (MRJAdapter) that wasn't compatible with recent versions of Java (Java 15 in particular).
* Fixed a long-standing problem with the Windows menu getting out of sync with the open windows.

Version: 1.2.2     11-JAN-2015
* Fixed a bug that could sometimes occur that would prevent the file dialog from working properly on Mac OS X and Linux platforms.
* Fixed a problem with the application bundle not working on recent versions of Mac OS X.
* Picked up a large number of code cleanups and updated libraries.

Version: 1.2.1     30-JUN-2012
* Fixed a bug that prevented the user from entering a number that started with a decimal point.

Version: 1.2.0    18-FEB-2012
* Modified to allow the user to input the specific heat ratio of the gas in question (gamma).

Version: 1.1.0    26-JUL-2011
* Corrected a round-off error.
* Updated to the latest versions of the underlying libraries.
* Replaced Ostermiller Utils with Bare Bones Browser Launch.  Much smaller footprint for the one feature I was using (launching a web browser).
* Ported the program over to the JScience package.
* Modernized the code and improved error messages.
* Developed a new application icon.
* The program no longer requires an installer on Windows or Linux.
* The program now requires Java 1.5 or later.

Version: 1.0.2    29-OCT-2008
* Fixed a bug that prevented the program from running on newer versions of Mac OS X.  Increased the accuracy of the shock angle solutions output (by tightening the tolerance on the equation solvers used).

Version: 1.0.1    30-APR-2005
* Fixed a bug in the calculation of the static pressure ratio (Pc/Pinf).

Version: 1.0.0    07-NOV-2004
* Original public release of the Supersonic Cone application.


Legal Notice:
Supersonic Cone is a program for computing the properties of supersonic air flow past a semi-infinite cone.
Copyright (C) 2004-2026  Joseph A. Huwaldt

This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software Foundation; either version 3 of the License, or (at your option) any later version.

This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU General Public License for more details.

You should have received a copy of the GNU General Public License along with this program.  If not, see:
    https://www.gnu.org/licenses/gpl-3.0.html

The source code for this program is available for download here:
https://github.com/JHuwaldt/SupersonicCone

Feel free to contact me if you have any problems or questions about this program.

Ad astra,

Joseph A. Huwaldt
jhuwaldt@mac.com
