/*
 *   SymbolIcon - Draws a parameter symbol as styled text: a symbol with a subscript.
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

import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;
import static java.util.Objects.requireNonNull;
import javax.swing.Icon;

/**
 * An Icon that draws a parameter symbol as styled text, the way it would be typeset in
 * an equation: a symbol in an italic serif font followed by a smaller, lowered,
 * italic subscript (for example, b<sub>w</sub>). Use it in place of an image of the
 * symbol. It draws in the foreground color of the component it is painted on.
 *
 * <p>A character followed by U+0304 (combining macron) is drawn with a bar over it, as
 * in "c̄" for the mean chord. Java's text layout does not place combining marks
 * reliably, so the bar is drawn as a line.</p>
 *
 * <p> Modified by: Joseph A. Huwaldt </p>
 *
 * @author Joseph A. Huwaldt, Date: December 11, 2026
 * @version December 11, 2026
 */
public class SymbolIcon implements Icon {

    /**
     * The combining macron character that marks the previous character for an overbar.
     */
    public static final char OVERBAR = '̄';

    private static final String FONT_FAMILY = Font.SERIF;
    private static final int SYMBOL_SIZE = 15;
    private static final int SUB_SIZE = 11;
    private static final int SUB_DROP = 5;      //  How far the subscript baseline is lowered.
    private static final int PAD = 1;           //  Space around the text.

    private static final FontRenderContext FRC
            = new FontRenderContext(new AffineTransform(), true, true);

    private final Run[] _runs;
    private final int _width, _height, _baseline;

    /**
     * Construct a symbol icon with an italic symbol.
     *
     * @param symbol    The main symbol, such as "b" or "AR". May not be null.
     * @param subscript The subscript, such as "w". May be null or empty for none.
     */
    public SymbolIcon(String symbol, String subscript) {
        this(symbol, subscript, false);
    }

    /**
     * Construct a symbol icon.
     *
     * @param symbol    The main symbol, such as "b" or "AR". May not be null.
     * @param subscript The subscript, such as "w". May be null or empty for none.
     * @param upright   If true, the main symbol is drawn upright rather than in italics
     *                  (typically used for upper case Greek letters such as Λ).
     */
    public SymbolIcon(String symbol, String subscript, boolean upright) {
        this(symbol, subscript, upright, null);
    }

    /**
     * Construct a symbol icon with an italic symbol and text following the subscript.
     *
     * @param symbol    The main symbol, such as "b". May not be null.
     * @param subscript The subscript, such as "e". May be null or empty for none.
     * @param suffix    Upright text drawn after the subscript at full size, such as "/2".
     *                  May be null or empty for none.
     */
    public SymbolIcon(String symbol, String subscript, String suffix) {
        this(symbol, subscript, false, suffix);
    }

    /**
     * Construct a symbol icon for something like a ratio, where the text following the
     * subscript has a subscript of its own, as in P<sub>c</sub>/P<sub>0</sub>.
     *
     * @param symbol          The main symbol, such as "P". May not be null.
     * @param subscript       The subscript, such as "c". May be null or empty for none.
     * @param suffix          Upright punctuation and italic symbol drawn after the
     *                        subscript, such as "/P". May be null or empty for none.
     * @param suffixSubscript The subscript of the suffix, such as "0". May be null or
     *                        empty for none.
     */
    public SymbolIcon(String symbol, String subscript, String suffix, String suffixSubscript) {
        this(symbol, subscript, false, suffix, suffixSubscript);
    }

    private SymbolIcon(String symbol, String subscript, boolean upright, String suffix) {
        this(symbol, subscript, upright, suffix, null);
    }

    private SymbolIcon(String symbol, String subscript, boolean upright, String suffix,
            String suffixSubscript) {
        requireNonNull(symbol);
        Font symFont = new Font(FONT_FAMILY, upright ? Font.PLAIN : Font.ITALIC, SYMBOL_SIZE);
        Font subFont = new Font(FONT_FAMILY, Font.ITALIC, SUB_SIZE);

        Run sym = new Run(symbol, symFont, 0);
        Run sub = (subscript == null || subscript.isEmpty()) ? null : new Run(subscript, subFont, SUB_DROP);
        List<Run> runs = new ArrayList<>();
        runs.add(sym);
        if (sub != null)
            runs.add(sub);
        if (suffix != null && !suffix.isEmpty())
            runs.add(new Run(suffix, new Font(FONT_FAMILY, Font.PLAIN, SYMBOL_SIZE), 0));
        if (suffixSubscript != null && !suffixSubscript.isEmpty())
            runs.add(new Run(suffixSubscript, subFont, SUB_DROP));
        _runs = runs.toArray(new Run[0]);

        //  Lay the runs out left to right and find the overall bounds relative to the baseline.
        double x = PAD, top = 0, bottom = 0;
        for (Run r : _runs) {
            r.x = x;
            x += r.advance;
            top = Math.min(top, r.top + r.dy);
            bottom = Math.max(bottom, r.bottom + r.dy);
        }
        _baseline = (int)Math.ceil(-top) + PAD;
        _width = (int)Math.ceil(x) + PAD;
        _height = _baseline + (int)Math.ceil(bottom) + PAD;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D)g.create();
        try {
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
            g2.setColor(c != null ? c.getForeground() : Color.BLACK);
            g2.translate(x, y + _baseline);
            for (Run r : _runs)
                r.paint(g2);
        } finally {
            g2.dispose();
        }
    }

    @Override
    public int getIconWidth() {
        return _width;
    }

    @Override
    public int getIconHeight() {
        return _height;
    }

    /**
     * Returns the distance from the top of the icon to the baseline of the main symbol.
     *
     * @return The distance from the top of the icon to the baseline of the main symbol.
     */
    public int getBaseline() {
        return _baseline;
    }

    /**
     * A piece of text in one font, with the positions of any characters to draw a bar
     * over.
     */
    private static class Run {

        final GlyphVector glyphs;
        final Font font;
        final double dy, advance, top, bottom;
        final Rectangle2D[] bars;   //  Overbar extents (in glyph coordinates) or null entries.
        double x;

        Run(String text, Font font, double dy) {
            this.font = font;
            this.dy = dy;

            //  Strip the overbar marks, remembering which characters they apply to.
            StringBuilder buf = new StringBuilder();
            boolean[] barred = new boolean[text.length()];
            for (int i = 0; i < text.length(); ++i) {
                char ch = text.charAt(i);
                if (ch == OVERBAR) {
                    if (buf.length() > 0)
                        barred[buf.length() - 1] = true;
                } else
                    buf.append(ch);
            }
            String plain = buf.toString();
            glyphs = font.createGlyphVector(FRC, plain);

            //  Italic glyphs lean right, so shift the bar right in proportion to its height.
            double slant = font.isItalic() ? 0.2 : 0;
            double gap = font.getSize2D() * 0.12;
            double thick = Math.max(1, font.getSize2D() / 14);
            double top = glyphs.getVisualBounds().getMinY();
            bars = new Rectangle2D[plain.length()];
            for (int i = 0; i < plain.length(); ++i) {
                if (!barred[i])
                    continue;
                Rectangle2D gb = glyphs.getGlyphVisualBounds(i).getBounds2D();
                double y = gb.getMinY() - gap - thick;
                double inset = gb.getWidth() * 0.08;
                bars[i] = new Rectangle2D.Double(gb.getMinX() + inset - slant * y, y,
                        gb.getWidth() - 2 * inset, thick);
                top = Math.min(top, y);
            }

            LineMetricsBounds lm = new LineMetricsBounds(font, plain);
            this.advance = glyphs.getLogicalBounds().getWidth();
            this.top = Math.min(top, -lm.ascent);
            this.bottom = lm.descent;
        }

        void paint(Graphics2D g2) {
            g2.drawGlyphVector(glyphs, (float)x, (float)dy);
            for (Rectangle2D bar : bars) {
                if (bar != null)
                    g2.fill(new Rectangle2D.Double(bar.getX() + x, bar.getY() + dy, bar.getWidth(), bar.getHeight()));
            }
        }
    }

    /**
     * The tight ascent and descent of a piece of text, so that the icon is no taller than
     * it needs to be.
     */
    private static class LineMetricsBounds {

        final double ascent, descent;

        LineMetricsBounds(Font font, String text) {
            Rectangle2D vb = font.createGlyphVector(FRC, text).getVisualBounds();
            ascent = -vb.getMinY();
            descent = Math.max(0, vb.getMaxY());
        }
    }
}
