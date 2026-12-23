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

import jahuwaldt.js.ParamTools.ParamVerifier;
import jahuwaldt.js.param.Parameter;
import java.awt.Component;
import java.util.ResourceBundle;
import javax.swing.JOptionPane;


/**
*  A parameter verifier that limits a value to a valid range and tells the user when a
*  value they typed was outside of it. The range check is separate from the dialog.
*
*  @author   Joseph A. Huwaldt  Date: December 23, 2026
*  @version  December 23, 2026
**/
public interface RangeVerifier extends ParamVerifier {
	
	/**
	*  Returns the key, in the application's string resources, of the message describing
	*  what is wrong with a value, or null if the value is valid.
	*
	*  @param value  The value input by the user.
	*  @return The message key or null.
	**/
	String problem(Parameter<?> value);
	
	/**
	*  Returns the value to use in place of one that has a problem: a limit of the valid
	*  range, or NaN to clear the parameter.
	*
	*  @param value  An invalid value input by the user.
	*  @return The replacement value.
	**/
	default Parameter<?> corrected(Parameter<?> value) {
		return Parameter.valueOf(Double.NaN, value.getUnit());
	}
	
	@Override
	default Parameter<?> check(Component root, Parameter<?> value) {
		String key = problem(value);
		if (key == null)
			return value;
		
		ResourceBundle bundle = ResourceBundle.getBundle("appStrings");
		JOptionPane.showMessageDialog(root, bundle.getString(key),
				bundle.getString("outOfRangeTitle"), JOptionPane.ERROR_MESSAGE);
		
		return corrected(value);
	}
}
