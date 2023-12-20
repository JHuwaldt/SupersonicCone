Supersonic Cone Source Code README
16-DEC-2023

Most of the source code for Supersonic cone is either protected by the Lesser General Public License (LesserGPL) or is public domain.  Copies of the LesserGPL license is provided along with the source code and the header of each source file indicates its legal status (LesserGPL, public domain, or not written by me).

The Supersonic Cone source code is 100% pure Java.  It uses a number of open source libraries.  Notes on each of those is provided here:

JScience, Version 4.3.1, License: JScience License
The JScience package (http://jscience.org) provides support for realtime programming and very fast implementations of collections.  In addition, there is a nice units package and some math/science packages.


Supersonic Cone is set up to use the Apache ant build system (http://ant.apache.org/).  To build SuperSonic Cone from the DOS or Unix command line, cd into the Supersonic Cone source directory, edit the "build.xml" file for your platform's needs (possibly to remove the MacOS specific build if you are not interested in that), and execute the "ant" command.  This will compile the program, place a double-clickable JAR file in the "dist" directory and create a MacOS application bundle in the "dist" directory if run from MacOS.

To execute the program, you would execute the following command under Windows (at the DOS prompt) or Linux/UNIX:

java -jar dist/SupersonicCone.jar

Or double-click on the JAR file found at that location.

On a Mac, you can just double-click on the application found under "dist".

That's all I can think of right now.  If you have any other problems with the source code, don't be afraid to contact me.

Ad astra,

Joseph A. Huwaldt
jhuwaldt@mac.com
