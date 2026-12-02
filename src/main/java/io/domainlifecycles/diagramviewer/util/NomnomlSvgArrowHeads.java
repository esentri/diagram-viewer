/*
 *     ________  .__
 *     \______ \ |__|____     ________________    _____
 *      |    |  \|  \__  \   / ___\_  __ \__  \  /     \
 *      |    |   \  |/ __ \_/ /_/  >  | \// __ \|  Y Y  \
 *     /_______  /__(____  /\___  /|__|  (____  /__|_|  /
 *             \/        \//_____/            \/      \/
 *     ____   ____.__
 *     \   \ /   /|__| ______  _  __ ___________
 *      \   Y   / |  |/ __ \ \/ \/ // __ \_  __ \
 *       \     /  |  \  ___/\     /\  ___/|  | \/
 *        \___/   |__|\___  >\/\_/  \___  >__|
 *                        \/            \/
 *
 *  Copyright 2025-2026 the original author or authors.
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *       https://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package io.domainlifecycles.diagramviewer.util;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Gives every arrow head of an SVG rendered by nomnoml (via Kroki) its own fill.
 * <p>
 * The SVG backend of nomnoml (1.7.0 and before) does not set the fill of an arrow head on its {@code <path>}, but on the
 * group enclosing all relationships - each arrow head overwrites it, so all of them end up with the fill of the arrow
 * head drawn last. Depending on the order of the relationships, the empty triangles of inheritance relationships
 * ({@code <:-}) are drawn filled, or the filled heads of directed relationships ({@code ->}) are drawn empty. Rendering
 * on a canvas, as nomnoml.com does, is not affected.
 * <p>
 * nomnoml draws both kinds of arrow heads as the closed path {@code [base corner, base, base corner, tip]}: an empty
 * triangle with its base point in the middle of the base corners, a filled head with its base point half way towards
 * the tip. The kind is told from that geometry. Diamonds are drawn in a group of their own and are not affected.
 */
public final class NomnomlSvgArrowHeads {

    /** nomnoml's default of {@code #fill}, its first color fills empty arrow heads. */
    static final String DEFAULT_FILL = "#eee8d5";

    /** nomnoml's default of {@code #stroke}, it fills filled arrow heads. */
    static final String DEFAULT_STROKE = "#33322E";

    private static final String NUMBER = "(-?\\d+(?:\\.\\d+)?)";
    private static final String POINT = NUMBER + " " + NUMBER;

    /** An arrow head as written by nomnoml's SVG backend, without a fill of its own. */
    private static final Pattern ARROW_HEAD = Pattern.compile(
        "<path d=\"M" + POINT + " L" + POINT + " L" + POINT + " L" + POINT + " Z\">");

    // all arrow heads are 10 long and 8 wide, the base point of a filled head is 5 away from the tip
    private static final double WIDTH_TO_LENGTH = 0.8;
    private static final double FILLED_BASE_TO_LENGTH = 0.5;
    private static final double TOLERANCE = 0.1;

    private NomnomlSvgArrowHeads() {
    }

    /**
     * @param svg     the SVG rendered from the nomnoml text
     * @param nomnoml the nomnoml text, whose directives {@code #fill} and {@code #stroke} define the colors
     * @return the SVG with every arrow head filled by itself; unchanged, if the arrow heads cannot be told apart, since
     * the directive {@code #fillArrows} makes all of them triangles
     */
    public static byte[] fill(byte[] svg, String nomnoml) {
        if (directive(nomnoml, "fillArrows").filter(Boolean::parseBoolean).isPresent()) {
            return svg;
        }
        String emptyFill = directive(nomnoml, "fill")
            .map(fill -> fill.split(";")[0].trim())
            .filter(fill -> !fill.isEmpty())
            .orElse(DEFAULT_FILL);
        String filledFill = directive(nomnoml, "stroke").orElse(DEFAULT_STROKE);

        Matcher matcher = ARROW_HEAD.matcher(new String(svg, StandardCharsets.UTF_8));
        StringBuilder result = new StringBuilder();
        while (matcher.find()) {
            String head = kind(matcher)
                .map(empty -> empty ? emptyFill : filledFill)
                .map(color -> matcher.group().replace("Z\">", "Z\" fill=\"" + color + "\">"))
                .orElse(matcher.group());
            matcher.appendReplacement(result, Matcher.quoteReplacement(head));
        }
        matcher.appendTail(result);
        return result.toString().getBytes(StandardCharsets.UTF_8);
    }

    /** @return true for an empty triangle, false for a filled head, nothing for any other closed path of four points */
    private static Optional<Boolean> kind(Matcher matcher) {
        double[] c = new double[8];
        for (int i = 0; i < c.length; i++) {
            c[i] = Double.parseDouble(matcher.group(i + 1));
        }
        double length = Math.hypot((c[0] + c[4]) / 2 - c[6], (c[1] + c[5]) / 2 - c[7]);
        if (length == 0 || !near(Math.hypot(c[0] - c[4], c[1] - c[5]) / length, WIDTH_TO_LENGTH)) {
            return Optional.empty();
        }
        double base = Math.hypot(c[2] - c[6], c[3] - c[7]) / length;
        if (near(base, 1)) {
            return Optional.of(true);
        }
        return near(base, FILLED_BASE_TO_LENGTH) ? Optional.of(false) : Optional.empty();
    }

    private static boolean near(double value, double expected) {
        return Math.abs(value - expected) <= TOLERANCE;
    }

    private static Optional<String> directive(String nomnoml, String key) {
        String prefix = "#" + key.toLowerCase(Locale.ROOT) + ":";
        return nomnoml.lines()
            .map(String::trim)
            .filter(line -> line.toLowerCase(Locale.ROOT).startsWith(prefix))
            .map(line -> line.substring(prefix.length()).trim())
            .reduce((first, second) -> second);
    }
}
