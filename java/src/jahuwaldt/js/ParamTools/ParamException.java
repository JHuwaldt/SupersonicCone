/*
 *   ParamException - Generic Exception thrown by Param classes.
 *
 *   Copyright (C) 2001-2016, by Joseph A. Huwaldt.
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

/**
 * Parameter methods may throw this exception whenever there is a problem.
 * 
 * <p> Modified by: Joseph A. Huwaldt </p>
 * 
 * @author Joseph A. Huwaldt, Date: October 6, 2001
 * @version March 28, 2016
 */
public class ParamException extends Exception {

    private static final long serialVersionUID = 7406064628981491722L;

    /**
     * Constructs a ParamException with the specified detail message. A detail message is
     * a String that describes this particular exception.
     *
     * @param msg The String containing a detail message.
     */
    public ParamException(String msg) {
        super(msg);
    }

    /**
     * Returns a short description of the ParamException.
     *
     * @return A short description of the Exception as a String.
     */
    @Override
    public String toString() {
        return getMessage();
    }

}
