import jahuwaldt.js.ParamTools.AutoParam;
import jahuwaldt.js.ParamTools.ParamDatabase;

import java.io.File;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/** Checks that everything the program looks up is actually there. */
class ResourcesTest {

    private static final File SHARED = new File(System.getProperty("test.sharedDir", "../shared"), "resources");
    private static final ResourceBundle BUNDLE = ResourceBundle.getBundle("appStrings");

    private static String read(File file) throws IOException {
        return new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
    }

    @Test
    void everyParameterHasASymbolTooltipAndHelp() throws Exception {
        ParamDatabase db = new ParamDatabase();
        ConeParams.build(db, BUNDLE, new URL(SHARED.toURI().toURL().toString()));
        List<String> labels = new ArrayList<>(ConeParams.INPUTS);
        labels.addAll(ConeParams.OUTPUTS);
        for (String label : labels) {
            AutoParam<?> p = (AutoParam<?>) db.get(label);
            assertNotNull(p.getSymbolIcon(), label + " symbol");
            assertFalse(p.getDescription().isEmpty(), label + " tooltip");
            assertTrue(p.isHelpAvail(), label + " help");
        }
    }

    @Test
    void everyHelpPageLinkAndImageExists() throws IOException {
        File help = new File(SHARED, "help");
        File[] pages = help.listFiles((dir, name) -> name.endsWith(".html"));
        assertNotNull(pages, "no help folder at " + help);
        assertEquals(ConeParams.INPUTS.size() + ConeParams.OUTPUTS.size(), pages.length);
        Pattern link = Pattern.compile("(?i)(?:href|src|background)=\"([^\"]+)\"");
        for (File page : pages) {
            Matcher m = link.matcher(read(page));
            while (m.find())
                assertTrue(new File(help, m.group(1)).isFile(), page.getName() + " refers to " + m.group(1));
        }
        //  Each parameter's page is named after its label.
        for (String label : ConeParams.INPUTS)
            assertTrue(new File(help, label + ".html").isFile(), label);
        for (String label : ConeParams.OUTPUTS)
            assertTrue(new File(help, label.replace('/', '_') + ".html").isFile(), label);
    }

    @Test
    void everyStringUsedByTheProgramExists() throws IOException {
        Pattern use = Pattern.compile("(?:RESBUNDLE|bundle|_bundle)\\.getString\\(\"(\\w+)\"\\)|return \"(\\w+Msg)\"|\\? null : \"(\\w+Msg)\"");
        File[] sources = new File("src").listFiles((dir, name) -> name.endsWith(".java"));
        assertNotNull(sources);
        int found = 0;
        for (File source : sources) {
            Matcher m = use.matcher(read(source));
            while (m.find()) {
                String key = m.group(1) != null ? m.group(1) : m.group(2) != null ? m.group(2) : m.group(3);
                assertTrue(BUNDLE.containsKey(key), source.getName() + " uses " + key);
                ++found;
            }
        }
        assertTrue(found > 20, "found only " + found);
    }

    @Test
    void imagesExist() {
        assertTrue(new File(SHARED, BUNDLE.getString("illustrationLabelImg")).isFile());
        assertTrue(new File(SHARED, BUNDLE.getString("illustrationLabelImg").replace(".png", "@2x.png")).isFile());
        assertNotNull(getClass().getClassLoader().getResource(BUNDLE.getString("applicationIconURL")));
        assertNotNull(getClass().getClassLoader().getResource(BUNDLE.getString("aboutTextURLStr")));
    }
}
