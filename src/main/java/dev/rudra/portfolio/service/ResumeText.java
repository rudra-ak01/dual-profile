package dev.rudra.portfolio.service;

import org.apache.pdfbox.pdmodel.font.encoding.GlyphList;
import org.apache.pdfbox.pdmodel.font.encoding.WinAnsiEncoding;

import java.text.Normalizer;
import java.util.Map;

/**
 * Makes text safe for the résumé PDF. The PDF uses the standard Helvetica font
 * (WinAnsi encoding), which every PDF reader and applicant tracking system
 * extracts reliably. Characters it cannot encode are replaced with a close
 * equivalent (arrows, special dashes and spaces), reduced to their base letter
 * (accents outside Latin-1) or dropped (emoji, symbols), so no "#" or blank
 * box ever appears in the document.
 */
public final class ResumeText {

    private static final Map<Integer, String> REPLACEMENTS = Map.ofEntries(
            Map.entry(0x2192, "->"), Map.entry(0x2190, "<-"), Map.entry(0x2194, "<->"), Map.entry(0x21D2, "=>"),
            Map.entry(0x2010, "-"), Map.entry(0x2011, "-"), Map.entry(0x2012, "-"), Map.entry(0x2015, "-"),
            Map.entry(0x2212, "-"), Map.entry(0x2264, "<="), Map.entry(0x2265, ">="), Map.entry(0x2248, "~"),
            Map.entry(0x2260, "!="), Map.entry(0x00A0, " "), Map.entry(0x2002, " "), Map.entry(0x2003, " "),
            Map.entry(0x2007, " "), Map.entry(0x2009, " "), Map.entry(0x202F, " "), Map.entry(0x200B, ""),
            Map.entry(0x200C, ""), Map.entry(0x200D, ""), Map.entry(0xFEFF, ""), Map.entry(0x2043, "-"),
            Map.entry(0x25CF, "•"), Map.entry(0x25AA, "•"), Map.entry(0x2219, "•"),
            // letters with a stroke have no accent to strip, so name them explicitly
            Map.entry(0x0141, "L"), Map.entry(0x0142, "l"), Map.entry(0x0110, "D"), Map.entry(0x0111, "d"),
            Map.entry(0x0126, "H"), Map.entry(0x0127, "h"), Map.entry(0x0131, "i"), Map.entry(0x0130, "I"),
            Map.entry(0x0166, "T"), Map.entry(0x0167, "t"), Map.entry(0x0180, "b"), Map.entry(0x01B6, "z"));

    private ResumeText() {
    }

    /** Cleans one line of text: safe characters only, whitespace collapsed. Null or blank gives null. */
    public static String line(String text) {
        if (text == null) {
            return null;
        }
        StringBuilder out = new StringBuilder(text.length());
        Normalizer.normalize(text, Normalizer.Form.NFC).codePoints().forEach(cp -> append(out, cp));
        String cleaned = out.toString().replaceAll("\\s+", " ").strip();
        return cleaned.isEmpty() ? null : cleaned;
    }

    /** True if the character prints in the PDF exactly as written. */
    static boolean encodable(int codePoint) {
        if (codePoint == ' ') {
            return true;
        }
        String glyph = GlyphList.getAdobeGlyphList().codePointToName(codePoint);
        return !".notdef".equals(glyph) && WinAnsiEncoding.INSTANCE.contains(glyph);
    }

    private static void append(StringBuilder out, int cp) {
        if (Character.isWhitespace(cp) || Character.isISOControl(cp)) {
            out.append(' ');
        } else if (REPLACEMENTS.containsKey(cp)) {
            out.append(REPLACEMENTS.get(cp));
        } else if (encodable(cp)) {
            out.appendCodePoint(cp);
        } else {
            // e.g. "ś" → "s": keep the base letter, drop the accent; symbols and emoji vanish.
            Normalizer.normalize(new String(Character.toChars(cp)), Normalizer.Form.NFKD).codePoints()
                    .filter(c -> Character.getType(c) != Character.NON_SPACING_MARK && encodable(c))
                    .forEach(out::appendCodePoint);
        }
    }
}
