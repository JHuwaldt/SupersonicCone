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

import jahuwaldt.aero.ConicalShock;
import jahuwaldt.js.ParamTools.AbstractParamMethod;
import jahuwaldt.js.param.Parameter;
import javax.measure.quantity.Angle;
import javax.measure.quantity.Dimensionless;
import javax.measure.unit.Unit;


/**
*  Calculates the oblique conical shock angle based on free-stream
*  Mach number and the cone half-angle.
*
*  <p>  Modified by:  Joseph A. Huwaldt   </p>
*
*  @author   Joseph A. Huwaldt  Date: November 1, 2004
*  @version  December 23, 2026
**/
public class ThetaSMethod extends AbstractParamMethod<Angle> implements SharedData, RangeVerifier {
	
	/**
	*  Constructor for this method.
	*
	*  @param   Mach  Label for the "free-stream Mach number" parameter.
	*  @param   thetaC  Label for the "cone half-angle" parameter.
	*  @param   gamma   Label fro the "ratio of specific heats" parameter.
	**/
	public ThetaSMethod(String Mach, String thetaC, String gamma) {
		_inputLabels = new String[3];
		_inputLabels[0] = Mach;
		_inputLabels[1] = thetaC;
		_inputLabels[2] = gamma;
	}
	
	
	/**
	*  Calculates the oblique conical shock angle based on the free-stream
	*  Mach number and the cone half-angle.
	*
	*  @param   inputs  Array of input parameters.
	*                   [0=free-stream Mach number (Mach), 1=cone half-angle (thetaC)].
	*  @return  Oblique conical shock angle.
	**/
    @Override
	public Parameter<Angle> calc(Parameter[] inputs) throws Exception {
		double Mach = inputs[0].doubleValue(Dimensionless.UNIT);
		double thetaC = inputs[1].doubleValue(Angle.UNIT);
		double gamma = inputs[2].getValue();
		
		conicalShock.setGamma(gamma);
		double thetaS = conicalShock.shockAngle(Mach, thetaC, ConicalShock.WEAK);
		
		return Parameter.valueOf(thetaS, Angle.UNIT);
	}

	/**
	*  The shock angle must be greater than 0 and no more than 90 degrees.
	**/
    @Override
	public String problem(Parameter<?> value) {
		double radians = value.doubleValue((Unit)Angle.UNIT);
		if (radians > Math.PI / 2 + 1e-12)
			return "thetaSMaxMsg";
		return radians > 0 ? null : "thetaSMinMsg";
	}
	
	/**
	*  An angle over 90 degrees becomes 90 degrees; a negative or zero angle is cleared.
	**/
    @Override
	public Parameter<?> corrected(Parameter<?> value) {
		if (value.getValue() > 0)
			return Parameter.HALFPI_ANGLE;
		return Parameter.valueOf(Double.NaN, value.getUnit());
	}

}
