README for:  Supersonic Cone
Written by:  Joseph A. Huwaldt <jhuwaldt@mac.com>
Version:  1.0.2
Date:  October 29, 2008
Web site:  http://homepage.mac.com/jhuwaldt/java/Applications/SupersonicCone/


Supersonic Cone is a Java program that allows you to easily compute some of the properties related to a cone moving through air at supersonic speeds.  The user needs to input any two (of three) inputs and all the other properties will be computed automatically.  For example, if you know the Mach number and cone half-angle, enter those, and the conical shock angle (along with a number of other properties) will be calculated automatically.  Or, you can enter the conical shock angle and the cone angle and the required free-stream Mach number will be calculated.

Technically, this program uses the technique of numerically solving the Taylor-Maccoll Ordinary Differential Equation (ODE) for supersonic flow past a semi-infinite cone as described in:  Anderson, J., "Modern Compressible Flow with Historical Perspective", McGraw-Hill Publishing Co., 1990, pg. 301.  A 1D root solver is used to back-solve for the input parameters to the Taylor-Maccoll equation.


Installation Instructions:

MacOS X:
You should have received this application as a compressed disk image file (SuperSonicCone_#.#.#_MacOSX.dmg).Ê This disk image file, when mounted (by double-clicking on it), should contain the application icon (Supersonic Cone.app, this readme file (README.txt), and some legal documents explaining the LGPL.

To install this program, simply drag the Supersonic Cone.app icon to a convenient location on your hard drive.Ê In MacOS X this is usually the "Applications" directory, but you are free to put it anywhere you want (aren't Macs great!).

The application file should work properly on MacOS X 10.2 or later right out of the box.Ê No additional software required.


Windows:
You will first have to make sure that you have the J2SE 1.3 or later installed on your computer.  If you do not, you can get it from:
http://java.sun.com

You should have received this application as a executable installer  file (SupersonicCone_#.#.#_Windows_installer.exe).Ê Run this installer.Ê It will make sure that everything gets put where it belongs.Ê If you have a previous version of this program installed, you need to "uninstall" the old version first.Ê You can find the uninstaller program in the same directory that you originally installed the program into or you can use "Start-Settings-Control Panels-Add/Remove Programs.


Linux (and many flavors of UNIX):
You will first have to make sure that you have the J2SE 1.3 or later installed on your computer and on your search path.Ê If you do not, you can get it from:
http://java.sun.com

You should have received this application as a executable shell script installer file (SupersonicCone_#.#.#_Linux_installer.bin).Ê After you have downloaded the installer, you will need to make it executable by changing it's permissions:

chmod a+x SupersonicCone_*_Linux_installer.bin

If you have a previous version of this program installed, you need to "uninstall" the old version first.Ê You can find the uninstaller program in the same directory that you originally installed the program into.

If you want to install Supersonic Cone into your account only, simply run the installer script.Ê It will make sure that everything gets put where it belongs.Ê If you want to install this program outside of your account, you can use the su utility to get super-user access:

su ./SupersonicCone_*_Linux_installer.bin


Revision History:

Version: 1.0.2    29-OCT-2008
Fixed a bug that prevented the program from running on newer versions of MacOS X.  Increased the accuracy of the shock angle solutions output (by tightening the tolerance on the equation solvers used).

Version: 1.0.1    30-APR-2005
Fixed a bug in the calculation of the static pressure ratio (Pc/Pinf).

Version: 1.0.0    07-NOV-2004
Original public reslease of the Supersonic Cone application.


Legal Notice:
Supersonic Cone is a program for computing the properties of supersonic air flow past a semi-infinite cone.

Please feel free to use any fragment of the code in this file that you need in your own work. As far as I am concerned, it's in the public domain. No permission is necessary or required. Credit is always appreciated if you use a large chunk or base a significant product on one of my examples, but that's not required either.

This code is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.

Portions of this program are protected by the GNU Lesser General Public License.  Please check the top of each source file for it's legal status.

Source code for this program is available from the following web site:
http://homepage.mac.com/jhuwaldt/java/Applications/SupersonicCone/

Feel free to contact me if you have any problems or questions about this program.

Ad astra,

Joseph A. Huwaldt
