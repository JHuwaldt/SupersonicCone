/*
 *   ParamDatabase - A database or collection of Param objects.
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

import java.io.IOException;
import java.io.PrintStream;
import java.io.Serializable;
import java.util.*;
import java.util.Map.Entry;
import static java.util.Objects.requireNonNull;
import javolution.util.FastMap;
import javolution.xml.XMLFormat;
import javolution.xml.XMLSerializable;
import javolution.xml.stream.XMLStreamException;

/**
 * <p>
 * A database of {@link Param} objects for use in my engineering programs.
 * </p>
 *
 * <p>
 * This database or collection can be used to store parameter objects used by a program.
 * The database is keyed off the parameter label. Therefore, all parameter labels must be
 * unique or new ones will overwrite old ones of the same name. The key must equal the
 * parameter's label. If you change the label of a parameter that is in a database with
 * {@link Param#setLabel}, the database is updated to use the new label. Note that any
 * AutoParam that refers to the parameter by its old label as an input will need to be updated.
 * </p>
 *
 * <p> Modified by: Joseph A. Huwaldt </p>
 *
 * @author Joseph A. Huwaldt, Date: January 10, 1998
 * @version March 28, 2016
 */
public class ParamDatabase implements Iterable<Param<?>>, Serializable, XMLSerializable {

    private static final long serialVersionUID = -194866493580603428L;

    /**
     * The database is in a Map.
     */
    private transient FastMap<String, Param<?>> theDB = new FastMap<>();

    //-----------------------------------------------------------------------------
    /**
     * Default constructor to return a reference to an empty parameter database.
     */
    public ParamDatabase() {
    }

    //-----------------------------------------------------------------------------
    /**
     * Returns the number of elements contained in the database.
     *
     * @return The number of elements contained in the database.
     */
    public int size() {
        return theDB.size();
    }

    /**
     * Returns true if the database contains no elements.
     *
     * @return Returns true if the database contains no elements, false otherwise.
     */
    public boolean isEmpty() {
        return theDB.isEmpty();
    }

    /**
     * Returns the key set for this parameter database. This is the set of parameter
     * labels stored in the database.
     *
     * @return The key set for this parameter database.
     */
    public Set<String> keySet() {
        return theDB.keySet();
    }

    /**
     * Returns true if the database contains an element for the given label.
     *
     * @param label The label for the parameter that we are looking for. May not be null.
     * @return Returns true if the database contains an element for the given label.
     */
    public boolean containsKey(String label) {
        return theDB.containsKey(requireNonNull(label));
    }

    /**
     * Gets the parameter associated with the specified label in the database.
     *
     * @param label The specified parameter label. May not be null.
     * @return The parameter for the label or null if the label is not defined in the
     *         database.
     * @see ParamDatabase#put
     */
    public Param<?> get(String label) {
        return theDB.get(requireNonNull(label));
    }

    /**
     * Puts the specified parameter into the database, using the specified label. The
     * parameter may be retrieved by doing a get() with the same label. The label and the
     * parameter cannot be null.
     *
     * @param label The specified label in the database. May not be null.
     * @param value The parameter to be added to the database. May not be null.
     * @return The old value of the label, or null if it did not exist in the database.
     * @throws IllegalArgumentException if the label is not the same as the parameter's label.
     * @see ParamDatabase#get
     */
    public Param<?> put(String label, Param<?> value) {
        requireNonNull(label);
        requireNonNull(value);
        if (!label.equals(value.getLabel()))
            throw new IllegalArgumentException("The key \"" + label
                    + "\" does not match the parameter's label \"" + value.getLabel() + "\".");

        Param<?> old = theDB.put(label, value);
        if (old != null && old != value)
            old.removeOwner(this);
        value.addOwner(this);
        return old;
    }

    /**
     * Puts all the parameters in the specified parameter database into this database.
     *
     * @param pdb The database to have all the parameter values added to this one. May not
     *            be null.
     */
    public void putAll(ParamDatabase pdb) {
        for (Param<?> param : new ArrayList<>(pdb.theDB.values()))
            put(param.getLabel(), param);
    }

    /**
     * Removes the parameter corresponding to the label. Does nothing if the label is not
     * present.
     *
     * @param label The label that needs to be removed. May not be null.
     * @return The value of label, or null if the label was not found.
     */
    public Param<?> remove(String label) {
        Param<?> param = theDB.remove(requireNonNull(label));
        if (param != null)
            param.removeOwner(this);
        return param;
    }

    /**
     * Clears the database so that it has no more elements in it.
     */
    public void clear() {
        for (Param<?> param : theDB.values())
            param.removeOwner(this);
        theDB.clear();
    }

    /**
     * Called by {@link Param#setLabel} to make sure that a parameter in this database can be
     * given a new label.
     *
     * @throws IllegalArgumentException if a different parameter already uses the new label.
     */
    void checkRelabel(Param<?> param, String newLabel) {
        Param<?> other = theDB.get(newLabel);
        if (other != null && other != param)
            throw new IllegalArgumentException("The label \"" + newLabel + "\" is already in use.");
    }

    /**
     * Called by {@link Param#setLabel} after a parameter in this database has been given a new
     * label, so that the database is keyed by the new label.
     */
    void relabel(Param<?> param, String oldLabel, String newLabel) {
        if (theDB.get(oldLabel) == param)
            theDB.remove(oldLabel);
        theDB.put(newLabel, param);
    }

    /**
     * Returns an iteration of the elements.
     */
    @Override
    public Iterator<Param<?>> iterator() {
        return theDB.values().iterator();
    }

    /**
     * Return the entry set for this database.
     *
     * @return The entry set for this database.
     */
    public Set<Entry<String, Param<?>>> entrySet() {
        return theDB.entrySet();
    }

    /**
     * Converts database to a rather lengthy String.
     *
     * @return String representation of the entire database.
     */
    @Override
    public String toString() {
        return theDB.toString();
    }

    /**
     * Method that lists out the contents of this database to a print stream; one
     * parameter per line.
     *
     * @param out The print stream to list the parameters out to. May not be null.
     */
    public void list(PrintStream out) {
        requireNonNull(out);
        for (Iterator<Param<?>> i = iterator(); i.hasNext();) {
            Param<?> aParam = i.next();
            out.println(aParam.toString());
        }
    }

    //-----------------------------------------------------------------------------
    /**
     * During serialization, this will write out each parameter in this parameter
     * database.
     */
    private void writeObject(java.io.ObjectOutputStream out) throws IOException {

        // Call the default write object method.
        out.defaultWriteObject();

        // Write out the number of methods we are going to write out.
        int size = theDB.size();
        out.writeInt(size);

        // Now loop over all the methods and write out each one.
        for (Param<?> theParam : this) {
            out.writeObject(theParam);
        }

    }

    /**
     * During de-serialization, this will handle the reading in of the list of methods
     * associated with this parameter.
     */
    private void readObject(java.io.ObjectInputStream in)
            throws IOException, ClassNotFoundException {

        // Call the default read object method.
        in.defaultReadObject();

        // Create a new database.
        theDB = new FastMap<>();

        // Read in the number of methods in the file.
        int size = in.readInt();

        // Loop over each method and read it in.
        for (int i = 0; i < size; ++i) {
            Param<?> theParam = (Param<?>)in.readObject();

            // Add the new method to the method list.
            put(theParam.getLabel(), theParam);
        }

    }

    /**
     * Holds the default XML representation for this object.
     */
    protected static final XMLFormat<ParamDatabase> XML = new XMLFormat<ParamDatabase>(ParamDatabase.class) {
        @Override
        public void read(XMLFormat.InputElement xml, ParamDatabase obj) throws XMLStreamException {
            while (xml.hasNext()) {
                Param<?> param = xml.getNext();
                obj.put(param.getLabel(), param);
            }

            //  Now that all the parameters have been read, connect the AutoParams to the
            //  database and to their equivalent parameters.
            for (Param<?> param : obj) {
                if (param instanceof AutoParam)
                    ((AutoParam<?>)param).finishXML(obj);
            }
        }

        @Override
        public void write(ParamDatabase obj, XMLFormat.OutputElement xml) throws XMLStreamException {
            Set<Map.Entry<String, Param<?>>> entries = obj.entrySet();
            for (Entry<String, Param<?>> entry : entries) {
                xml.add(entry.getValue());
            }
        }
    };

}
