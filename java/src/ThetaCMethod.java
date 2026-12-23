/**
*   Please feel free to use any fragment of the code in this file that you need
*   in your own work. As far as I am concerned, it's in the public domain. No
*   permission is necessary or required. Credit is always appreciated if you
*   use a large chunk or base a significant product on one of my examples,
*   but that's not required either.
*
*   This code is distributed in the hope that it will be useful,
*   but WITHOUT ANY WARRANTY; without even the implied warranty of
*   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
*
*      --- Joseph A. Huwaldt
**/

import jahuwaldt.js.ParamTools.AbstractParamMethod;
import jahuwaldt.js.param.Parameter;
import javax.measure.quantity.Angle;
import javax.measure.quantity.Dimensionless;
import javax.measure.unit.Unit;


/**
*  Calculates the cone half-angle based on the free stream Mach number
*  and the oblique conical shock angle.
*
*  <p>  Modified by:  Joseph A. Huwaldt   </p>
*
*  @author   Joseph A. Huwaldt  Date: November 1, 2004
*  @version  December 23, 2026
**/
public class ThetaCMethod extends AbstractParamMethod<Angle> implements SharedData, RangeVerifier {
	
	/**
	*  Constructor for this method.
	*
	*  @param   Mach  Label for the "free-stream Mach number" parameter.
	*  @param   thetaS  Label for the "shock angle" parameter.
	*  @param   gamma   Label fro the "ratio of specific heats" parameter.
	**/
	public ThetaCMethod(String Mach, String thetaS, String gamma) {
		_inputLabels = new String[3];
		_inputLabels[0] = Mach;
		_inputLabels[1] = thetaS;
		_inputLabels[2] = gamma;
	}
	
	
	/**
	*  Calculates the Mach number using the conical shock model object
	*  found in the SharedData interface.
	*
	*  @param   inputs  Array of input parameters.
	*                   [0=free-stream Mach number (Mach), 1=oblique shock angle (thetaS)].
	*  @return  Cone half-angle (thetaC)
	**/
    @Override
	public Parameter<Angle> calc(Parameter[] inputs) {
		double Mach = inputs[0].doubleValue(Dimensionless.UNIT);
		double thetaS = inputs[1].doubleValue(Angle.UNIT);
		double gamma = inputs[2].getValue();
		
		conicalShock.setGamma(gamma);
		double thetaC = conicalShock.coneAngle(Mach, thetaS);
		
		return Parameter.valueOf(thetaC, Angle.UNIT);
	}

	/**
	*  The cone half-angle must be at least 0 and less than 90 degrees.
	**/
    @Override
	public String problem(Parameter<?> value) {
		double radians = value.doubleValue((Unit)Angle.UNIT);
		if (radians < 0)
			return "thetaCMinMsg";
		return radians < Math.PI / 2 - 1e-12 ? null : "thetaCMaxMsg";
	}
	
	/**
	*  A negative angle becomes 0; an angle of 90 degrees or more is cleared.
	**/
    @Override
	public Parameter<?> corrected(Parameter<?> value) {
		if (value.getValue() < 0)
			return Parameter.ZERO_ANGLE;
		return Parameter.valueOf(Double.NaN, value.getUnit());
	}

}
