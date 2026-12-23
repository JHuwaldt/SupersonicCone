/*
 *   AbstractParamMethod - A partial implementation of an object that contains a method used to calculate an AutoParam.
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

import javolution.xml.stream.XMLStreamException;
import javolution.xml.XMLFormat;
import javax.measure.quantity.Quantity;

/**
 * The base class for various parameter method objects which contain a method for
 * calculating a given parameter's value from a given list of input parameter values.
 * 
 * <p> Modified by: Joseph A. Huwaldt  </p>
 * 
 * @author Joseph A. Huwaldt, Date: February 1, 1998
 * @version March 28, 2016
 * @param <Q> The Quantity (unit type) for the parameter this input panel displays.
 */
public abstract class AbstractParamMethod<Q extends Quantity> implements ParamMethod<Q>, java.io.Serializable {

    private static final long serialVersionUID = -8376041720168366632L;
    
    /**
     * Array to hold labels of input parameters. Subclasses must create and fill in this
     * array.
     */
    protected String[] _inputLabels;

    /**
     * Do not allow users of this class to use the default constructor.
     */
    protected AbstractParamMethod() { }

    /**
     * Returns true if the inputs for this parameter are appropriate for this method.
     * Normally, "valid" means that the values for the input parameters are within a
     * certain range. The default implementation always returns true.
     *
     * @param pdb    The parameter database containing all the input parameters.
     * @param inputs The list of parameter labels for the inputs for this method.
     * @return true if the inputs for this parameter are appropriate for this method.
     */
    @Override
    public boolean validInputs(ParamDatabase pdb, String[] inputs) {
        return true;
    }

    /**
     * Returns the number of inputs required by this method (the number of input parameter
     * labels passed to the constructor when this object was instantiated).
     *
     * @return Returns the number of input values required by this method.
     */
    @Override
    public int getNumInputs() {
        if (_inputLabels != null)
            return _inputLabels.length;

        return 0;
    }

    /**
     * Returns the label of the input parameter specified by "index".
     *
     * @param index Index into the input label array for the label to be returned.
     * @return Returns the label for the input parameter specified.
     * @exception ArrayIndexOutOfBoundsException Thrown if index is &lt; 0 or greater than
     * the number of parameters available.
     */
    @Override
    public String getInputLabel(int index) throws ArrayIndexOutOfBoundsException {
        return _inputLabels[index];
    }

    /**
     * Returns the array of all the input parameter labels.
     *
     * @return The array of all input parameter label strings is returned.
     */
    @Override
    public String[] getAllLabels() {
        return _inputLabels;
    }

    //-----------------------------------------------------------------------------
    /**
     * Holds the default XML representation for parameter methods. A method is saved as
     * its class and the list of labels of its input parameters (<code>Input</code>
     * elements). It is re-created using the public constructor of its class that takes
     * one String (an input label) per input.
     */
    @SuppressWarnings({"rawtypes", "unchecked"})
    protected static final XMLFormat<AbstractParamMethod> XML = new XMLFormat<AbstractParamMethod>(AbstractParamMethod.class) {

        @Override
        public AbstractParamMethod newInstance(Class<AbstractParamMethod> cls, InputElement xml) throws XMLStreamException {
            java.util.List<String> labels = new java.util.ArrayList<>();
            String label;
            while ((label = xml.get("Input", String.class)) != null)
                labels.add(label);

            int n = labels.size();
            for (java.lang.reflect.Constructor<?> c : cls.getConstructors()) {
                Class<?>[] types = c.getParameterTypes();
                if (types.length != n)
                    continue;
                boolean allStrings = true;
                for (Class<?> t : types)
                    allStrings &= (t == String.class);
                if (!allStrings)
                    continue;
                try {
                    return (AbstractParamMethod)c.newInstance((Object[])labels.toArray(new String[n]));
                } catch (ReflectiveOperationException | RuntimeException e) {
                    throw new XMLStreamException("Could not create parameter method " + cls.getName(), e);
                }
            }
            throw new XMLStreamException("Parameter method " + cls.getName()
                    + " has no public constructor taking " + n + " String input label(s).");
        }

        @Override
        public void read(InputElement xml, AbstractParamMethod obj) throws XMLStreamException {
            //  Nothing to do; everything was read when the method was created.
        }

        @Override
        public void write(AbstractParamMethod obj, OutputElement xml) throws XMLStreamException {
            String[] labels = obj.getAllLabels();
            if (labels != null) {
                for (String label : labels)
                    xml.add(label, "Input", String.class);
            }
        }
    };
}
