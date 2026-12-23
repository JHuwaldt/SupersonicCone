/**
*  SupersonicCone  -- A Java application that calculates flow properties for a cone in supersonic flow.
*  Copyright (C) 2004-2026, Joseph A. Huwaldt
*
*  This program is free software; you can redistribute it and/or
*  modify it under the terms of the GNU General Public License
*  as published by the Free Software Foundation; either version 3
*  of the License, or (at your option) any later version.
*  
*  This program is distributed in the hope that it will be useful,
*  but WITHOUT ANY WARRANTY; without even the implied warranty of
*  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
*  GNU General Public License for more details.
*
*  You should have received a copy of the GNU General Public License
*  along with this program.  If not, see <https://www.gnu.org/licenses/>.
**/
import jahuwaldt.js.ParamTools.*;
import jahuwaldt.util.BrowserHelp;
import jahuwaldt.util.GeneralFormat;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.ResourceBundle;
import javax.measure.quantity.Angle;
import javax.measure.quantity.Dimensionless;
import javax.measure.unit.NonSI;
import javax.measure.unit.Unit;


/**
*  Declares the parameters of the Supersonic Cone program and how each is calculated.
*
*  @author   Joseph A. Huwaldt  Date: December 23, 2026
*  @version  December 23, 2026
**/
public final class ConeParams {
	
	/** The labels of the parameters that the user inputs. */
	public static final List<String> INPUTS = Collections.unmodifiableList(
			Arrays.asList("Mach", "thetaC", "thetaS", "gamma"));
	
	/** The labels of the parameters that are only calculated. */
	public static final List<String> OUTPUTS = Collections.unmodifiableList(
			Arrays.asList("TT/T", "PT/P", "rhoT/rho", "Tc/T0", "Pc/P0", "rhoc/rho0", "Mc"));
	
	/** The ratio of specific heats of air. */
	public static final double DEFAULT_GAMMA = 1.4;
	
	private ConeParams() { }
	
	/**
	*  Creates all the parameters used by this program in the given database.
	*
	*  @param db        An empty database to hold the parameters.
	*  @param bundle    The application's string resources (tooltips).
	*  @param helpBase  The folder holding the "help" folder, or null for no help buttons.
	*  @throws java.lang.Exception if the parameters could not be set up.
	**/
	@SuppressWarnings({"unchecked", "rawtypes"})
	public static void build(ParamDatabase db, ResourceBundle bundle, URL helpBase) throws Exception {
		Unit DEG = NonSI.DEGREE_ANGLE;
		Unit[] angularUnits = { DEG, Angle.UNIT };
		
		AutoParamInputs inputs = new AutoParamInputs();
		inputs.theDatabase = db;
		inputs.numFormat = new GeneralFormat();
		
		Builder add = new Builder(inputs, bundle, helpBase);
		Unit ONE = Dimensionless.UNIT;
		
		MachMethod mach = new MachMethod("thetaC", "thetaS", "gamma");
		ThetaCMethod thetaC = new ThetaCMethod("Mach", "thetaS", "gamma");
		ThetaSMethod thetaS = new ThetaSMethod("Mach", "thetaC", "gamma");
		
		add.param("gamma", "gamma", new SymbolIcon("\u03B3", null), ONE, null, null, new GammaVerifier())
				.setValue(DEFAULT_GAMMA);
		add.param("Mach", "Mach", new SymbolIcon("M", "\u221E"), ONE, null, mach, mach);
		add.param("thetaC", "thetaC", new SymbolIcon("\u03B8", "c"), DEG, angularUnits, thetaC, thetaC);
		add.param("thetaS", "thetaS", new SymbolIcon("\u03B8", "s"), DEG, angularUnits, thetaS, thetaS);
		add.param("TT/T", "TT_T", new SymbolIcon("T", "T", "/T"), ONE, null,
				new TT_TMethod("Mach", "thetaS", "gamma"), null);
		add.param("PT/P", "PT_P", new SymbolIcon("P", "T", "/P"), ONE, null,
				new PT_PMethod("Mach", "thetaS", "gamma"), null);
		add.param("rhoT/rho", "rhoT_rho", new SymbolIcon("\u03C1", "T", "/\u03C1"), ONE, null,
				new RhoT_RhoMethod("Mach", "thetaS", "gamma"), null);
		add.param("Tc/T0", "Tc_T0", new SymbolIcon("T", "c", "/T", "\u221E"), ONE, null,
				new Tc_T0Method("Mach", "thetaS", "gamma"), null);
		add.param("Pc/P0", "Pc_P0", new SymbolIcon("P", "c", "/P", "\u221E"), ONE, null,
				new Pc_P0Method("Mach", "thetaS", "gamma"), null);
		add.param("rhoc/rho0", "rhoc_rho0", new SymbolIcon("\u03C1", "c", "/\u03C1", "\u221E"), ONE, null,
				new Rhoc_Rho0Method("Mach", "thetaS", "gamma"), null);
		add.param("Mc", "Mc", new SymbolIcon("M", "c"), ONE, null,
				new McMethod("Mach", "thetaS", "gamma"), null);
		
		//	Have each parameter link up with the parameters that it depends on.
		AutoParam.linkAllParams(db);
	}
	
	/**
	*  Clears every parameter, then puts the ratio of specific heats back to that of air.
	*
	*  @param db  The database created by build().
	**/
	public static void clearAll(ParamDatabase db) {
		AutoParam.clearAllParams(db);
		AutoParam<?> gamma = (AutoParam<?>)db.get("gamma");
		gamma.setValue(DEFAULT_GAMMA);
		gamma.updateChildren();
	}
	
	/** Creates one parameter at a time. */
	private static class Builder {
		private final AutoParamInputs<?> _inputs;
		private final ResourceBundle _bundle;
		private final URL _helpBase;
		
		Builder(AutoParamInputs<?> inputs, ResourceBundle bundle, URL helpBase) {
			_inputs = inputs;
			_bundle = bundle;
			_helpBase = helpBase;
		}
		
		/**
		*  Creates a parameter. The key names its tooltip resource and help page.
		**/
		@SuppressWarnings({"unchecked", "rawtypes"})
		AutoParam<?> param(String label, String key, SymbolIcon symbol, Unit units, Unit[] availUnits,
				ParamMethod method, ParamVerifier verifier) throws MalformedURLException {
			AutoParamInputs inputs = _inputs;
			inputs.label = label;
			inputs.desc = _bundle.getString(key + "ToolTip");
			inputs.symbolIcon = symbol;
			inputs.theUnits = units;
			inputs.availUnits = availUnits;
			inputs.theMethod = method;
			inputs.verifierMethod = verifier;
			AutoParam<?> param = new AutoParam(inputs);
			if (_helpBase != null)
				param.setHelp(null, new BrowserHelp(new URL(_helpBase, "help/" + key + ".html")));
			return param;
		}
	}
}
