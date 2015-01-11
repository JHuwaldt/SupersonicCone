Supersonic Cone Source Code README
11-JAN-2015

Most of the source code for Supersonic cone is either protected by the Lesser General Public License (LesserGPL) or is public domain.  Copies of the LesserGPL license is provided along with the source code and the header of each source file indicates it's legal status (LesserGPL, public domain, or not written by me).

The Supersonic Cone source code is 100% pure Java.  It uses a number of open source libraries.  Notes on each of those is provided here:

MRJAdapter, Version 1.0.8, License: LGPL
The MRJAdapter library (https://mrjadapter.dev.java.net/) is used to provide MacOS X specific behavior.  This library will do something appropriate on non-Mac platforms, but adds specific behavior that Mac users expect (Mac users are very particular you know).

Bare Bones Browser Launch, Version 3.1, License: Public Domain
The Bare Bones Browser Launch package is used to enable the program to open up the user's default web browser and point it to a specified URL (for example, when the user clicks on a URL in the About Box).

JScience, Version 4.3.1, License: JScience License
The JScience package (http://jscience.org) provides support for realtime programming and very fast implementations of collections.  In addition, there is a nice units package and some math/science packages.


Supersonic Cone is set up to use the Apache ant build system (http://ant.apache.org/).  To build SuperSonic Cone from the DOS or Unix command line, cd into the Supersonic Cone source directory, edit the "build.xml" file for your platform's needs (possibly to remove the MacOS X specific build if you are not interested in that), and execute the "ant" command.  This will compile the program, place a double-clickable JAR file in the "dist" directory and create a MacOS X application bundle in the "dist" directory.

To execute the program, you would execute the following command under Windows (at the DOS prompt) or Linux/UNIX:

java -jar dist/SupersonicCone.jar

Or double-click on the JAR file found at that location.

On a Mac, you can just double-click on the application found under "dist".

That's all I can think of right now.  If you have any other problems with the source code, don't be afraid to contact me.

Ad astra,

Joseph A. Huwaldt
jhuwaldt@mac.com
