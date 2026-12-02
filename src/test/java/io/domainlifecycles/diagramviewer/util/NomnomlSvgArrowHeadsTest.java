package io.domainlifecycles.diagramviewer.util;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.assertThat;

class NomnomlSvgArrowHeadsTest {

    // the arrow heads of "[A] <:- [B]" and "[C] -> [D]", as rendered by Kroki, enclosed in the group whose fill they share
    private static final String INHERITANCE_HEAD = "<path d=\"M18.8 45.3 L13.5 45.3 L8.2 45.3 L13.5 32.0 Z\">";
    private static final String DIRECTED_HEAD = "<path d=\"M75.7 58.7 L81.0 65.3 L86.3 58.7 L81.0 72.0 Z\">";
    private static final String SVG = "<g transform=\"translate(20, 20)\" fill=\"#33322E\">"
        + "<path d=\"M13.5 45.3 L13.5 52 L13.5 72 L13.5 72.0 \" fill=\"none\"></path>"
        + INHERITANCE_HEAD + "</path>"
        + "<path d=\"M81.0 32.0 L81 52 L81 65.3 L81.0 65.3 \" fill=\"none\"></path>"
        + DIRECTED_HEAD + "</path>"
        + "</g>";

    @Test
    void GivenArrowHeadsWithoutFill_WhenFill_ThenInheritanceHeadIsEmptyAndDirectedHeadIsFilled() {

        // when
        String result = fill(SVG, "[A] <:- [B]\n[C] -> [D]");

        // then
        assertThat(result)
            .contains("<path d=\"M18.8 45.3 L13.5 45.3 L8.2 45.3 L13.5 32.0 Z\" fill=\"#eee8d5\">")
            .contains("<path d=\"M75.7 58.7 L81.0 65.3 L86.3 58.7 L81.0 72.0 Z\" fill=\"#33322E\">")
            .contains("<path d=\"M13.5 45.3 L13.5 52 L13.5 72 L13.5 72.0 \" fill=\"none\">");
    }

    @Test
    void GivenFillAndStrokeDirectives_WhenFill_ThenArrowHeadsUseTheirColors() {

        // when
        String result = fill(SVG, "#fill: #ffffff; #fdf6e3\n#stroke: #000000\n[A] <:- [B]\n[C] -> [D]");

        // then
        assertThat(result)
            .contains("L13.5 32.0 Z\" fill=\"#ffffff\">")
            .contains("L81.0 72.0 Z\" fill=\"#000000\">");
    }

    @Test
    void GivenFillArrowsDirective_WhenFill_ThenSvgIsUnchanged() {

        // when
        String result = fill(SVG, "#fillArrows: true\n[A] <:- [B]\n[C] -> [D]");

        // then
        assertThat(result).isEqualTo(SVG);
    }

    @Test
    void GivenDiamond_WhenFill_ThenItKeepsTheFillOfItsOwnGroup() {

        // given
        String diamond = "<g fill=\"#33322E\"><path d=\"M18.8 41.3 L13.5 50.7 L8.2 41.3 L13.5 32.0 Z\"></path></g>";

        // when
        String result = fill(diamond, "[A] +- [B]");

        // then
        assertThat(result).isEqualTo(diamond);
    }

    private static String fill(String svg, String nomnoml) {
        return new String(NomnomlSvgArrowHeads.fill(svg.getBytes(StandardCharsets.UTF_8), nomnoml), StandardCharsets.UTF_8);
    }
}
