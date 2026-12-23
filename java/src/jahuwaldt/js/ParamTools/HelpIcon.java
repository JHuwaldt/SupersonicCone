/*
 *   HelpIcon - A question mark in a circle, drawn for help buttons.
 *
 *   Copyright (C) 2026, by Joseph A. Huwaldt.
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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.GlyphVector;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import javax.swing.Icon;
import javax.swing.UIManager;

/**
 * A question mark inside a thin circle, in the text color: the same look as the help
 * buttons of the Swift version (the "questionmark.circle" symbol). It is drawn rather
 * than loaded from an image, so it is sharp at any screen resolution and follows the
 * look and feel's text color.
 *
 * @author Joseph A. Huwaldt, Date: December 14, 2026
 * @version December 14, 2026
 */
public class HelpIcon implements Icon {

    private final int _size;
    private final float _alpha;

    /**
     * Create a help icon.
     *
     * @param size  The width and height of the icon in pixels.
     * @param alpha The opacity of the icon, from 0 (invisible) to 1 (solid). A lower
     *              value makes a lighter icon, for a button that is being pressed.
     */
    public HelpIcon(int size, float alpha) {
        _size = size;
        _alpha = Math.max(0, Math.min(1, alpha));
    }

    @Override
    public int getIconWidth() {
        return _size;
    }

    @Override
    public int getIconHeight() {
        return _size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);

            Color color = textColor(c);
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(),
                    Math.round(color.getAlpha() * _alpha)));

            //  The circle.
            float stroke = 1.2f * _size / 15f;
            g2.setStroke(new BasicStroke(stroke));
            g2.draw(new Ellipse2D.Float(x + stroke / 2, y + stroke / 2, _size - stroke, _size - stroke));

            //  The question mark, centered by its outline rather than by the font's metrics.
            Font base = (c != null && c.getFont() != null) ? c.getFont() : new Font(Font.DIALOG, Font.PLAIN, 12);
            Font font = base.deriveFont(Font.BOLD, 0.72f * _size);
            GlyphVector glyph = font.createGlyphVector(g2.getFontRenderContext(), "?");
            Rectangle2D bounds = glyph.getVisualBounds();
            float gx = (float) (x + (_size - bounds.getWidth()) / 2 - bounds.getX());
            float gy = (float) (y + (_size - bounds.getHeight()) / 2 - bounds.getY());
            g2.fill(glyph.getOutline(gx, gy));

        } finally {
            g2.dispose();
        }
    }

    /**
     * The color to draw in: the component's text color, gray when it is disabled.
     */
    private static Color textColor(Component c) {
        Color color = null;
        if (c != null && !c.isEnabled())
            color = UIManager.getColor("Label.disabledForeground");
        if (color == null)
            color = UIManager.getColor("Label.foreground");
        if (color == null && c != null)
            color = c.getForeground();
        if (color == null)
            color = Color.BLACK;
        return color;
    }
}
