/*
 *   ParamMethod - Interface for objects that contain a method used to calculate an AutoParam.
 *
 *   Copyright (C) 1998-2016, by Joseph A. Huwaldt.
 *   All rights reserved.
 *   
 *   This library is free software; you can redistribute it and/or
 *   modify it under the terms of the GNU Lesser General Public
 *   License as published by the Free Software Foundation; either
 *   version 3 of the License, or (at your option) any later version.
 *   
 *   This library is distributed in the hope that it will be useful,
 *   but WITHOUT ANY WARRANTY; without even the implied warranty of
 *   MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the GNU
 *   Lesser General Public License for more details.
 *
 *  You should have received a copy of the GNU Lesser General Public License
 *  along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */
package jahuwaldt.js.ParamTools;

import jahuwaldt.js.param.Parameter;
import javax.measure.quantity.Quantity;

/**
 * The interface for various parameter method objects which contain a method for
 * calculating a given parameter's value from a given list of input parameter values.
 *
 * <p> Modified by: Joseph A. Huwaldt  </p>
 *
 * @author Joseph A. Huwaldt, Date: February 1, 1998
 * @version March 28, 2016
 * @param <Q> The Quantity (unit type) for the parameter this method returns.
 */
public interface ParamMethod<Q extends Quantity> {

    /**
     * Calculates the parameter value with a given set of input values. If an exception is
     * thrown, it will be intercepted and reported back to the user by the
     * {@link AutoParamInput} class.
     *
     * @param inputs
     * @return
     * @throws java.lang.Exception
     */
    @SuppressWarnings("rawtypes")
    public Parameter<Q> calc(Parameter[] inputs) throws Exception;

    /**
     * Returns true if the inputs for this parameter are appropriate for this method.
     * Normally, "valid" means that the values for the input parameters are within a
     * certain range.
     *
     * @param pdb    The parameter database containing all the input parameters.
     * @param inputs The list of parameter labels for the inputs for this method.
     * @return true if the inputs for this parameter are appropriate for this method.
     */
    public boolean validInputs(ParamDatabase pdb, String[] inputs);

    /**
     * Returns the number of inputs required by this method (the number of input parameter
     * labels passed to the constructor when this object was instantiated).
     *
     * @return Returns the number of input values required by this method.
     */
    public int getNumInputs();

    /**
     * Returns the label of the input parameter specified by "index".
     *
     * @param index Index into the input label array for the label to be returned.
     * @return Returns the label for the input parameter specified.
     * @exception ArrayIndexOutOfBoundsException Thrown if index is &lt; 0 or greater than
     * the number of parameters available.
     */
    public String getInputLabel(int index) throws ArrayIndexOutOfBoundsException;

    /**
     * Returns the array of all the input parameter labels.
     *
     * @return The array of all input parameter label strings is returned.
     */
    public String[] getAllLabels();

}
