/*
 *   ParamDBInputPanel - Panel that neatly displays ParamInput boxes.
 *
 *   Copyright (C) 1998-2025, by Joseph A. Huwaldt.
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

import jahuwaldt.swing.undo.ExtendedUndoManager;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.net.MalformedURLException;
import java.text.MessageFormat;
import java.util.Iterator;
import java.util.List;
import static java.util.Objects.requireNonNull;
import java.util.ResourceBundle;
import javax.swing.JPanel;

/**
 * A panel that displays the input boxes for a set of parameters in a parameter database.
 *
 * <p> Modified by: Joseph A. Huwaldt </p>
 *
 * @author Joseph A. Huwaldt, Date: November 23, 1997
 * @version May 16, 2025
 */
public class ParamDBInputPanel extends JPanel {

    private static final long serialVersionUID = 3988173152776697237L;

    /**
     * Construct a new parameter database input panel.
     *
     * @param pdb       The parameter database to display the input boxes for. May not be
     *                  null.
     * @param pLabels   Parameter labels indicating the order the parameter should appear
     *                  in the display. If <code>null</code> is passed, then the
     *                  parameters are displayed in the order that they appear in the
     *                  parameter database.
     * @param columns   The number of columns to use when displaying the input boxes.
     * @param resBundle The resource bundle for this application's strings. Must include
     *                  "paramNotFoundMsg". May not be null.
     * @param undo      Support for undo/redo. If <code>null</code> is passed, then there
     *                  will be no undo/redo support.
     * @throws java.net.MalformedURLException
     */
    @SuppressWarnings("null")
    public ParamDBInputPanel(ParamDatabase pdb, List<String> pLabels, int columns, ResourceBundle resBundle,
            ExtendedUndoManager undo) throws MalformedURLException {
        super(new GridBagLayout());
        GridBagLayout gridbag = (GridBagLayout)this.getLayout();

        requireNonNull(pdb);
        requireNonNull(resBundle);
        if (columns < 1)
            throw new IllegalArgumentException("columns must be at least 1: " + columns);
        int xPos = 0, yPos = 0;

        //  Set up for grid layout.
        GridBagConstraints constraints = new GridBagConstraints();
        
        //  If we don't have parameter labels indicating order, get an iterator that
        //  will deliver parameters in an arbitrary order.
        Iterator<Param<?>> iterator = null;
        int size;
        if (pLabels == null) {
            iterator = pdb.iterator();
            size = pdb.size();
        } else
            size = pLabels.size();
        
        //  Loop over elements in database, placing each one in this container.
        for (int i = 0; i < size; ++i) {
            buildConstraints(constraints, xPos, yPos, 1, 1, 100 / columns, 10);
            constraints.fill = GridBagConstraints.BOTH;     //  How the component should fill cell.
            constraints.anchor = GridBagConstraints.CENTER; //  Justification in cell

            //  Get the next element from database.
            AutoParam<?> theParam;
            String label;
            if (pLabels != null) {
                label = pLabels.get(i);
                theParam = autoParam(pdb.get(label), label);

            } else {
                Param<?> p = iterator.next();
                label = p.getLabel();
                theParam = autoParam(p, label);
            }

            if (theParam == null) {
                String msg = MessageFormat.format(resBundle.getString("paramNotFoundMsg"), label);
                throw new NullPointerException(msg);
            }

            //  Create text field for inputing this parameter's value.
            AutoParamInput thePI = new AutoParamInput(theParam);
            if (undo != null)
                thePI.addUndoableEditListener(undo);
            gridbag.setConstraints(thePI, constraints);
            this.add(thePI);

            ++xPos;
            if (xPos >= columns) {
                xPos = 0;
                ++yPos;
            }
        }

    }

    private static AutoParam<?> autoParam(Param<?> p, String label) {
        if (p != null && !(p instanceof AutoParam))
            throw new IllegalArgumentException("Parameter \"" + label + "\" is not an AutoParam.");
        return (AutoParam<?>)p;
    }

    /**
     * Fills in the GridBagConstraints record for a given component with input items.
     *
     * @param gx Grid (cell) indices for this component in the x direction (1 == 2nd
     *           column).
     * @param gy Grid (cell) indices for this component in the y direction (3 == 4th row).
     * @param gw The number of cells this component spans in the X-direction.
     * @param gh The number of cells this component spans in the Y-direction.
     * @param wx Proportional width of this grid cell compared to others.
     * @param wy Proportional height of this grid cell compared to others.
     */
    private static void buildConstraints(GridBagConstraints gbc, int gx, int gy,
            int gw, int gh, int wx, int wy) {
        gbc.gridx = gx;
        gbc.gridy = gy;

        gbc.gridwidth = gw;
        gbc.gridheight = gh;

        gbc.weightx = wx;
        gbc.weighty = wy;

    }

}
