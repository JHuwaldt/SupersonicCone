/**
*  SupersonicCone  -- A Java application that calculates flow properties for a cone in supersonic flow.
*  Copyright (C) 2004-2012, Joseph A. Huwaldt
*
*  This program is free software; you can redistribute it and/or
*  modify it under the terms of the GNU General Public License
*  as published by the Free Software Foundation; either version 2
*  of the License, or (at your option) any later version.
*  
*  This program is distributed in the hope that it will be useful,
*  but WITHOUT ANY WARRANTY; without even the implied warranty of
*  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
*  GNU General Public License for more details.
*
*  You should have received a copy of the GNU General Public License
*  along with this program; if not, write to the Free Software
*  Foundation, Inc., 59 Temple Place - Suite 330, Boston, MA  02111-1307, USA.
*  Or visit:  http://www.gnu.org/licenses/gpl.html
**/
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.Container;
import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import java.util.Date;
import java.util.List;
import java.util.ArrayList;
import java.util.ResourceBundle;
import java.text.NumberFormat;
import java.text.DecimalFormat;
import java.text.DateFormat;
import java.net.URL;
import java.net.MalformedURLException;
import java.io.File;
import java.io.BufferedWriter;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.StringWriter;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.event.HyperlinkEvent;
import javax.swing.event.HyperlinkListener;

import javax.measure.unit.Unit;
import javax.measure.unit.SI;
import javax.measure.unit.NonSI;
import javax.measure.quantity.*;

import com.centerkey.utils.BareBonesBrowserLaunch;

import net.roydesign.mac.MRJAdapter;
import net.roydesign.app.QuitJMenuItem;
import net.roydesign.app.AboutJMenuItem;
import net.roydesign.ui.StandardMacAboutFrame;

import jahuwaldt.swing.MDIApplication;
import jahuwaldt.swing.AppUtilities;

import jahuwaldt.util.BrowserHelp;
import jahuwaldt.util.GeneralFormat;
import jahuwaldt.js.ParamTools.*;


/**
*  Application that allows the user to compute the properties related
*  to a cone moving through air at supersonic speeds.
*
*  <p>  Modified by:  Joseph A. Huwaldt  </p>
*
*  @author  Joseph A. Huwaldt   Date:  October 24, 2004
*  @version April 26, 2014
**/
public class SupersonicCone extends MDIApplication implements SharedData {
	private static final short	WIN_WIDTH = 680;				//	Application frame width & height.
	private static final short	WIN_HEIGHT = 550;
	
	//  A count of how many windows have been opened.
	private static int _windowCount = 0;
	
	/**
	*  The resource bundle for this application.
	*  The ResourceBundle below contains all of the strings used in this
	*  application.  ResourceBundles are useful for localizing applications.
	*  New localities can be added by adding additional properties files.
	**/
	private static final ResourceBundle _resBundle = ResourceBundle.getBundle("appStrings", java.util.Locale.getDefault());
	

    /**
    *  Entry point for this application.  This is where it starts up from.
    **/
	public static void main( String[] args ) {
	    try {
			// Set the system look and feel to hide that hideous Java LAF.
			AppUtilities.setSystemLAF();

			// Create an instance of our application.
			SupersonicCone application = new SupersonicCone(_resBundle.getString("appName"));
		
		} catch (ParamException e) {
		    e.printStackTrace();
		    JOptionPane.showMessageDialog( null, e.getMessage(), _resBundle.getString("paramErrorTitle"),
													JOptionPane.ERROR_MESSAGE );
			System.exit(0);
		    
	    } catch (MalformedURLException e) {
		    e.printStackTrace();
		    JOptionPane.showMessageDialog( null, e.getMessage(), _resBundle.getString("paramDispErrorTitle"),
													JOptionPane.ERROR_MESSAGE );
			System.exit(0);
			
	    } catch (Throwable e) {
			e.printStackTrace();
			AppUtilities.showException(null, _resBundle.getString("unexpectedTitle"),
							_resBundle.getString("unexpectedMsg"), e);
			System.exit(0);
		}
	    
	}
	
	/**
	*  Constructor for our standard atmosphere application.
	*
	*  @param aName The name for the application.
	**/
	public SupersonicCone(String aName) throws Exception {
	    super(aName);
		
		//  Create the menu bar.
		JMenuBar menuBar = createMenuBar(false);
	    
		// Add the menu bar to this application.
		//  Cause the application to stay open when the last window is closed under MacOS.
		//  When the last window is closed, a menu bar will remain for the application with no
		//  window open.  This is standard MacOS behavior and will do nothing on other platforms.
		setFramelessJMenuBar( menuBar );
		
		//  Create a main window frame for this application.
		AppWindow window = new AppWindow(aName);
		this.addWindow(window);
		window.setVisible(true);
		
	}
	

	//-----------------------------------------------------------------------------------
	/**
	*  Handle the user choosing the "New..." from the File
	*  menu.  Creates and returns a reference to a new document window.
	**/
	public Frame handleNew( ActionEvent event ) {
		Frame window = null;
		try {
		
			// Create an empty instance of this application's window.
			window = new AppWindow(_resBundle.getString("appName"));
			this.addWindow(window);
			window.setVisible(true);

		} catch (ParamException e) {
			e.printStackTrace();
		    JOptionPane.showMessageDialog( null, e.getMessage(), _resBundle.getString("paramErrorTitle"),
													JOptionPane.ERROR_MESSAGE );
		    
	    } catch (MalformedURLException e) {
		    e.printStackTrace();
		    JOptionPane.showMessageDialog( null, e.getMessage(), _resBundle.getString("paramDispErrorTitle"),
													JOptionPane.ERROR_MESSAGE );
			
	    } catch (Exception e) {
			e.printStackTrace();
			AppUtilities.showException(null, _resBundle.getString("unexpectedTitle"),
							_resBundle.getString("unexpectedMsg"), e);
	    }

		return window;
	}


	/**
	*  Initializes and displays the menus associated with this application.
	**/
	private JMenuBar createMenuBar(boolean windowsMenu) throws NoSuchMethodException {

		//  Create a menu bar.
		JMenuBar menuBar = new JMenuBar();
	
		// Set up the file menu.
		int row=0;
		String[][] menuStrings = new String[6][3];
		menuStrings[row][0] = _resBundle.getString("newItemText");
		menuStrings[row][1] = _resBundle.getString("newItemKey");
		menuStrings[row][2] = "handleNew";
		++row;
		menuStrings[row][0] = _resBundle.getString("openItemText");
		menuStrings[row][1] = _resBundle.getString("openItemKey");
		menuStrings[row][2] = null;
		++row;
		++row;	//	Blank line
		menuStrings[row][0] = _resBundle.getString("closeItemText");
		menuStrings[row][1] = _resBundle.getString("closeItemKey");
		menuStrings[row][2] = "handleClose";
		++row;
		menuStrings[row][0] = _resBundle.getString("saveItemText");
		menuStrings[row][1] = _resBundle.getString("saveItemKey");
		menuStrings[row][2] = null;
		++row;
		menuStrings[row][0] = _resBundle.getString("saveAsItemText");
		menuStrings[row][1] = null;
		menuStrings[row][2] = null;

		JMenu menu = AppUtilities.buildMenu( this, _resBundle.getString("fileMenuText"), menuStrings );
		menuBar.add( menu );
		
		//  Add a Quit menu item.
		QuitJMenuItem quit = this.getQuitJMenuItem();
		quit.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				handleQuit(e);
			}
		});
		if (!quit.isAutomaticallyPresent()) {
			menu.addSeparator();
			menu.add(quit);
		}
			
		// Set up the edit menu.
		row=0;
		menuStrings = new String[6][3];
		menuStrings[row][0] = _resBundle.getString("undoItemText");
		menuStrings[row][1] = _resBundle.getString("undoItemKey");
		menuStrings[row][2] = null;
		++row;
		menuStrings[row][0] = _resBundle.getString("redoItemText");
		menuStrings[row][1] = null;
		menuStrings[row][2] = null;
		++row;
		++row;	//	Blank line.
		menuStrings[row][0] = _resBundle.getString("cutItemText");
		menuStrings[row][1] = _resBundle.getString("cutItemKey");
		menuStrings[row][2] = null;
		++row;
		menuStrings[row][0] = _resBundle.getString("copyItemText");
		menuStrings[row][1] = _resBundle.getString("copyItemKey");
		menuStrings[row][2] = null;
		++row;
		menuStrings[row][0] = _resBundle.getString("pasteItemText");
		menuStrings[row][1] = _resBundle.getString("pasteItemKey");
		menuStrings[row][2] = null;
		
		menu = AppUtilities.buildMenu( this, _resBundle.getString("editMenuText"), menuStrings );
		menuBar.add( menu );
		
		//  Create a Window's menu.
		if (windowsMenu) {
			menu = this.newWindowsMenu(_resBundle.getString("windowsMenuText"));
			menuBar.add(menu);
		}
		
		//	Create an about menu item.
		AboutJMenuItem about = createAboutMenuItem();

		//	Create a "Help" menu for non-MacOS platforms.
		if (!about.isAutomaticallyPresent()) {
			//	Create Help menu.
			menu = new JMenu(_resBundle.getString("helpMenuText"));
			menuBar.add(menu);
			
			//	Add the "About" item to the Help menu.
			menu.add(about);
		}
		
		return menuBar;
	}

	/**
	*  Create an about menu item for use in this application.
	**/
	public AboutJMenuItem createAboutMenuItem() {
	
		AboutJMenuItem about = this.getAboutJMenuItem();
		about.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				//  Load in the application's icon image.
				Icon appIcon = null;
				
				try {
					URL imgURL = ClassLoader.getSystemResource( _resBundle.getString("applicationIconURL") );
					appIcon = new ImageIcon(imgURL);
				} catch (Exception ex) {ex.printStackTrace();}
				
				if (appIcon == null)
					//  Use a generic icon since this app can't read it's custom icon.
					appIcon = UIManager.getIcon("OptionPane.informationIcon");
				
				//  Read in the about box text information.
				String credits = readAboutText(_resBundle.getString("aboutTextURLStr"));
				
				String aName = _resBundle.getString("appName");
				String aVersion = _resBundle.getString("appVersion");
				String aModDate = _resBundle.getString("appModDate");
				String copyright = _resBundle.getString("copyright");
				StandardMacAboutFrame f = new StandardMacAboutFrame(aName, aVersion + " - " + aModDate);
				f.setApplicationIcon(appIcon);
				f.setCopyright(copyright);
				f.setCredits(credits, "text/html");
				f.setHyperlinkListener(new HyperlinkListener() {
					public void hyperlinkUpdate(HyperlinkEvent e) {
						if (e.getEventType() == HyperlinkEvent.EventType.ACTIVATED) {
							//  Display the selected URL in the default browser for this platform.
							BareBonesBrowserLaunch.openURL(e.getURL().toString());
						}
					}
				});
				f.setVisible(true);
			}
		});
		
		return about;
	}

	/**
	*  Method that handles reading in the contents of the text region of the about box from a text file.
	**/
	private String readAboutText(String urlStr) {
		String text = null;
		try {
		
			URL url = ClassLoader.getSystemResource(urlStr);
			
			InputStreamReader reader = new InputStreamReader( url.openStream(), "UTF-8" );
			StringWriter writer = new StringWriter();
			int character = reader.read();
			while (character != -1) {
				writer.write(character);
				character = reader.read();
			}
			text = writer.toString();
			
		} catch (IOException e) {
			e.printStackTrace();
			
			//  Create a standard set of credits if we didn't find the text file.
			text = "<html><body><b>Author:</b><br>Joseph A. Huwaldt<br>";
			text += "<a href=\"mailto:jhuwaldt@me.com\">jhuwaldt@me.com</a><br>";
			text += "<P ALIGN=CENTER><BR>" + getResourceBundle().getString("appName") + " comes with ABSOLUTELY NO WARRANTY;";
			text += "</body></html>";
		}
		
		return text;
	}


	//-----------------------------------------------------------------------------------
	/**
	*  The main window frame for this application.
	**/
	private class AppWindow extends JFrame {
	
		//  A database to hold our parameters.
		private ParamDatabase _pdb = new ParamDatabase();
	
		//	The application name.
		private String _appName = _resBundle.getString("appName");
		
		
		/**
		*  Construct a new application window instance.
		*
		*  @param aName  The name of this application.
		**/
		public AppWindow(String aName) throws Exception {
			super (aName + (++_windowCount>1?" " + String.valueOf(_windowCount):""));
		
			//  Have the window dispose of itself when it closes.
			this.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
		
			//  Create a menu bar for this window.
			JMenuBar menuBar = createMenuBar(true);
			setJMenuBar(menuBar);
	    
			//	Create parameter objects for each of this program's parameters.
			initParams();
			
			//	Layout the content of the frame.
			Container cp = this.getContentPane();
			cp.setLayout(new BorderLayout());
			
			// Create an info region at the top.
			cp.add(layoutInfoRgn(aName, _resBundle.getString("versionTxt") + " " + _resBundle.getString("appVersion"),
					_resBundle.getString("writtenByTxt") + "  " + _resBundle.getString("appAuthor"),
					_resBundle.getString("appModDate")), BorderLayout.NORTH);

			JPanel centerPanel = new JPanel(new BorderLayout());
			cp.add(centerPanel, BorderLayout.CENTER);
			
			//  Load the illustration image into the center of the window.
			URL imgURL = SupersonicCone.class.getResource(_resBundle.getString("illustrationLabelImg"));
			ImageIcon icon = new ImageIcon(imgURL);
			centerPanel.add(new JLabel(icon), BorderLayout.CENTER);
			
			//	Display input boxes for all the parameters in this window.
			//	Create a list of parameters for the top parameter panel.
			List<String> pLabels = new ArrayList();
			pLabels.add("Mach");
			pLabels.add("thetaC");
			pLabels.add("thetaS");
			pLabels.add("gamma");
			
			//	Add the input parameters to be displayed to the window.
			centerPanel.add(layoutOrderedParams(_pdb, pLabels, true), BorderLayout.NORTH);
			
			//	Create a list of parameters for the bottom parameter panel.
			pLabels.clear();
			pLabels.add("TT/T");
			pLabels.add("PT/P");
			pLabels.add("rhoT/rho");
			pLabels.add("Tc/T0");
			pLabels.add("Pc/P0");
			pLabels.add("rhoc/rho0");
			pLabels.add("Mc");

			//	Add the output parameters to be displayed to the window.
			centerPanel.add(layoutOrderedParams(_pdb, pLabels, false), BorderLayout.SOUTH);

			//  Size the window and then display it.
			AppUtilities.positionWindow( this, WIN_WIDTH, WIN_HEIGHT );
			
		}
		

		/**
		*  Sets the title for this frame to the specified string.  Also notifies the main
		*  application class so that the "Windows" menu gets updated too.
		*
		*  @param  title The title to be displayed in the frame's border.
		*                A null value is treated as an empty string, "".
		**/
		public void setTitle(String title) {
			super.setTitle(title);
			SupersonicCone.this.windowTitleChanged(this);
		}
		
		/**
		*  Creates and lays out a panel that contains the header information
		*  and "clear all" button.
		*
		*  @param  label1  The primary message to display in the info region.
		*  @param  label2  The secondary message to display in the info region.
		*  @return A panel containing the header information and clear all button.
		**/
		private JPanel layoutInfoRgn(String label1, String label2, String label3, String label4) {
			
			JPanel infoRgnPanel = new JPanel(new BorderLayout());
			
			// Place information labels.
			Box infoPanel1 = new Box(BoxLayout.Y_AXIS);
			JLabel infoLabel = new JLabel(label1);
			infoPanel1.add(infoLabel);
			infoPanel1.add(Box.createVerticalStrut(5));
			infoLabel = new JLabel(label2);
			infoPanel1.add(infoLabel);

			Box infoPanel2 = new Box(BoxLayout.Y_AXIS);
			infoLabel = new JLabel(label3);
			infoPanel2.add(infoLabel);
			infoPanel2.add(Box.createVerticalStrut(5));
			infoLabel = new JLabel(label4);
			infoPanel2.add(infoLabel);

			Box infoPanel3 = new Box(BoxLayout.X_AXIS);
			infoPanel3.add(infoPanel1);
			infoPanel3.add(Box.createHorizontalStrut(40));
			infoPanel3.add(infoPanel2);

			infoRgnPanel.add(infoPanel3, BorderLayout.WEST);
			
			//	Place Clear button.
			JButton clearAllButton = new JButton(_resBundle.getString("clearAllBtnStr"));
			clearAllButton.addActionListener(new ActionListener() {
					public void actionPerformed( ActionEvent evt ) {
						AutoParam.clearAllParams(_pdb);
					}
				});
			clearAllButton.setToolTipText(_resBundle.getString("clearAllToolTip"));
			infoRgnPanel.add(clearAllButton, BorderLayout.EAST);
			
			infoRgnPanel.setBorder(new EmptyBorder(10,20,10,20));
			
			return infoRgnPanel;
		}

		/**
		*  Lays out the selected parameters in the parameter database by
		*  adding them as components in a grid bag layout to a new panel
		*  and returning that panel.
		*
		*  @param  pdb      The parameter database being used by this
		*                   program.
		*  @param  pLabels  An list of string labels for the parameters that are
		*                   to be displayed.
		*  @param  enabled  Set to true to enable the text edit boxes for editing, false to disable them.
		*  @return A panel containing all the parameter input boxes.
		**/
		private JPanel layoutOrderedParams(ParamDatabase pdb, List<String> pLabels, boolean enabled) throws MalformedURLException {
			int columns = 3;
			int xPos=0, yPos=0;
			
			//	Set up for grid layout.
			GridBagConstraints constraints = new GridBagConstraints();
			GridBagLayout gridbag = new GridBagLayout();
			JPanel panel = new JPanel(gridbag);
			
			//	Loop over elements in database, placing each one in this container.
			for (String label : pLabels) {
				AppUtilities.buildConstraints(constraints, xPos,yPos, 1,1, 100/columns, 10);
				constraints.fill = GridBagConstraints.BOTH;		//	How the component should fill cell.
				constraints.anchor = GridBagConstraints.CENTER;	//	Justification in cell
				
				//	Get the next element from database.
				AutoParam theParam = (AutoParam)pdb.get(label);
				
				if (theParam == null)
					throw new NullPointerException(_resBundle.getString("paramNotFoundMsg1") + " " + label
								+ " " + _resBundle.getString("paramNotFoundMsg2"));
					
				//	Create text field for inputing this parameter's value.
				AutoParamInput thePI = new AutoParamInput( theParam );
				thePI.setEditable(enabled);
				gridbag.setConstraints(thePI, constraints);
				panel.add(thePI);
				
				++xPos;
				if (xPos >= columns) {
					xPos = 0;
					++yPos;
				}
			}
			
			return panel;
		}
			

		/**
		*  Initialize all the parameter objects used by this program.
		**/
		public void initParams() throws Exception {
			
		//  Create lists of units according to type.
			Unit DEG = NonSI.DEGREE_ANGLE;
			Unit[] angularUnits = {	DEG, Angle.UNIT };
			
		//	Create an object to contain the inputs we are using.
			AutoParamInputs inputs = new AutoParamInputs();
			inputs.theDatabase = _pdb;
			inputs.numFormat = new GeneralFormat();
			
		//	Gamma number parameter
			inputs.label = "gamma";
			inputs.desc = "Ratio of specific heats.";
			inputs.symbolURL = getResource("GammaLabelImg");
			inputs.theUnits = Dimensionless.UNIT;
			inputs.availUnits = null;
			inputs.theMethod = null;
			inputs.verifierMethod = new GammaVerifier();
			AutoParam aParam = new AutoParam( inputs );
			aParam.setValue(1.4);
			
		//	Mach number parameter
			inputs.label = "Mach";
			inputs.desc = "Free-stream Mach number.";
			inputs.symbolURL = getResource("MinfLabelImg");
			inputs.theUnits = Dimensionless.UNIT;
			inputs.availUnits = null;
			inputs.theMethod = new MachMethod("thetaC", "thetaS", "gamma");
			inputs.verifierMethod = (ParamVerifier)inputs.theMethod;
			aParam = new AutoParam( inputs );
			
		//  Cone half-angle paramter.
			inputs.label = "thetaC";
			inputs.desc = "Cone half-angle.";
			inputs.symbolURL = getResource("thetaCLabelImg");
			inputs.theUnits = DEG;
			inputs.availUnits = angularUnits;
			inputs.theMethod = new ThetaCMethod("Mach", "thetaS", "gamma");
			inputs.verifierMethod = (ParamVerifier)inputs.theMethod;
			aParam = new AutoParam( inputs );
			
		//  Shock angle paramter.
			inputs.label = "thetaS";
			inputs.desc = "Oblique shock wave angle.";
			inputs.symbolURL = getResource("thetaSLabelImg");
			inputs.theUnits = DEG;
			inputs.availUnits = angularUnits;
			inputs.theMethod = new ThetaSMethod("Mach", "thetaC", "gamma");
			inputs.verifierMethod = (ParamVerifier)inputs.theMethod;
			aParam = new AutoParam( inputs );
			
		//  Total temperature ratio paramter.
			inputs.label = "TT/T";
			inputs.desc = "Total-temp. to static temp. ratio at cone surface.";
			inputs.symbolURL = getResource("TT_TLabelImg");
			inputs.theUnits = Dimensionless.UNIT;
			inputs.availUnits = null;
			inputs.theMethod = new TT_TMethod("Mach", "thetaS", "gamma");
			inputs.verifierMethod = null;
			aParam = new AutoParam( inputs );
			
		//  Total pressure ratio paramter.
			inputs.label = "PT/P";
			inputs.desc = "Total-pressure to static pressure ratio at cone surface.";
			inputs.symbolURL = getResource("PT_PLabelImg");
			inputs.theUnits = Dimensionless.UNIT;
			inputs.availUnits = null;
			inputs.theMethod = new PT_PMethod("Mach", "thetaS", "gamma");
			inputs.verifierMethod = null;
			aParam = new AutoParam( inputs );
			
		//  Total density ratio paramter.
			inputs.label = "rhoT/rho";
			inputs.desc = "Total-density to static density ratio at cone surface.";
			inputs.symbolURL = getResource("rhoT_rhoLabelImg");
			inputs.theUnits = Dimensionless.UNIT;
			inputs.availUnits = null;
			inputs.theMethod = new RhoT_RhoMethod("Mach", "thetaS", "gamma");
			inputs.verifierMethod = null;
			aParam = new AutoParam( inputs );
			
		//  Ratio of static temperature at the cone surface to the free-
		//  stream static temperature paramter.
			inputs.label = "Tc/T0";
			inputs.desc = "Static temp. at cone surface to free-stream static temp. ratio.";
			inputs.symbolURL = getResource("Tc_TinfLabelImg");
			inputs.theUnits = Dimensionless.UNIT;
			inputs.availUnits = null;
			inputs.theMethod = new Tc_T0Method("Mach", "thetaS", "gamma");
			inputs.verifierMethod = null;
			aParam = new AutoParam( inputs );
			
		//  Ratio of static pressure at the cone surface to the free-
		//  stream static pressure paramter.
			inputs.label = "Pc/P0";
			inputs.desc = "Static pressure at cone surface to free-stream static pressure ratio.";
			inputs.symbolURL = getResource("Pc_PinfLabelImg");
			inputs.theUnits = Dimensionless.UNIT;
			inputs.availUnits = null;
			inputs.theMethod = new Pc_P0Method("Mach", "thetaS", "gamma");
			inputs.verifierMethod = null;
			aParam = new AutoParam( inputs );
			
		//  Ratio of static density at the cone surface to the free-
		//  stream static density paramter.
			inputs.label = "rhoc/rho0";
			inputs.desc = "Static density at cone surface to free-stream static density ratio.";
			inputs.symbolURL = getResource("rhoC_rhoinfLabelImg");
			inputs.theUnits = Dimensionless.UNIT;
			inputs.availUnits = null;
			inputs.theMethod = new Rhoc_Rho0Method("Mach", "thetaS", "gamma");
			inputs.verifierMethod = null;
			aParam = new AutoParam( inputs );
			
		//  Mach number at the surface of the cone.
			inputs.label = "Mc";
			inputs.desc = "Mach number at the cone surface.";
			inputs.symbolURL = getResource("McLabelImg");
			inputs.theUnits = Dimensionless.UNIT;
			inputs.availUnits = null;
			inputs.theMethod = new McMethod("Mach", "thetaS", "gamma");
			inputs.verifierMethod = null;
			aParam = new AutoParam( inputs );
			
		//	Have each parameter link up with the parameters that it depends on.
			AutoParam.linkAllParams(_pdb);
		}
		
		/**
		*  Method that uses the Java class loader to return the URL to a resource with the
		*  specified resource bundle item name.
		**/
		private URL getResource(String resName) {
			return this.getClass().getResource(_resBundle.getString(resName));
		}
		
	}   //  end class AppWindow
	
}   //  end class SupersonicCone
