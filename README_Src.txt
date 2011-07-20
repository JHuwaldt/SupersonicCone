Supersonic Cone Source Code README
29-OCT-2008

Most of the source code for Supersonic cone is either protected by the Lesser General Public License (LesserGPL) or is public domain.  Copies of the LesserGPL license is provided along with the source code and the header of each source file indicates it's legal status (LesserGPL, public domain, or not written by me).

Below, when I say "this program", I mean Supersonic Cone.

This program uses the open source MRJ Adapter library (http://www.roydesign.net/mrjadapter/) to provide MacOS X specific behavior.  This library will do something appropriate on non-Mac platforms, but adds specific behavior that Mac users expect (Mac users are very particular you know).  I have included the 1.1 version of this library with this archive for your convenience.  When compiling and running this program, just make sure that MRJAdapter.jar is on your class path.

This program uses the open source Ostermiller's Browser Opener package (http://www.ostermiller.org/utils/Browser.html) to handle the user clicking on hyperlinks in the about box.  I have included the 1.03.00 version of the Ostermiller Utilities with this archive for your convenience.  When compiling and running this program, just make sure that ostermillerutils.jar is on your class path.

To compile this program on a Windows platform (at the DOS prompt), you would execute the following command:

cd SupersonicConeSrc

javac -classpath JARs\MRJAdapter.jar;JARs\ostermillerutils.jar;. *.java

Under UNIX (or MacOS X) you would use the following command:

javac -classpath JARs/MRJAdapter.jar:JARs/ostermillerutils.jar:. *.java

The only difference is the path and file separation characters.

To execute the program, you would execute the following command under Windows (at the UNIX prompt):

java -cp JARs/MRJAdapter.jar:JARs/ostermillerutils.jar:. SupersonicConeApp

That's all I can think of right now.  If you have any other problems with the source code, don't be afraid to contact me.

Ad astra,

Joseph A. Huwaldt
jhuwaldt@mac.com
