/**
 * Please feel free to use any fragment of the code in this file that you need in your own
 * work. As far as I am concerned, it's in the public domain. No permission is necessary
 * or required. Credit is always appreciated if you use a large chunk or base a
 * significant product on one of my examples, but that's not required either.
 *
 * This code is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY;
 * without even the implied warranty of MERCHANTABILITY or FITNESS FOR A PARTICULAR
 * PURPOSE.
 *
 * --- Joseph A. Huwaldt
 */
package jahuwaldt.io;

import java.io.*;
import static java.util.Objects.nonNull;
import static java.util.Objects.requireNonNull;
import java.util.jar.JarEntry;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * This is a utility class of static methods for working with JAR archive files.
 *
 * <p> Modified by: Joseph A. Huwaldt </p>
 *
 * @author Joseph A. Huwaldt, Date: July 17, 2011
 * @version September 16, 2016
 */
public class JarUtils {
    //  This class now requires Java 1.7 or later!

    /**
     * A list of characters that are illegal on some of the file systems supported by this
     * program. The characters in this list include:
     * \n,\r,\t,\0,\f,',?,*,<,>,|,",:,~,@,!,#,[,],=,+,;, and ','.
     *
     */
    public static final char[] ILLEGAL_CHARACTERS
            = {'\n', '\r', '\t', '\0', '\f', '`', '?', '*', '<', '>', '|', '\"', ':', '~', '@', '!', '#',
                '[', ']', '=', '+', ';', ','};

    private static final int BUFFER_SIZE = 2048;

    /**
     * Extracts a JAR archive file to the specified directory. If the JAR archive contains
     * files with characters that might be illegal on some file systems, those characters
     * are replaced with underline characters, '_'.
     *
     * @param input  An InputStream from a JAR archive. May not be null.
     * @param outDir The directory to extract the JAR file into. May not be null.
     * @throws java.io.IOException if there is any problem extracting the JAR file.
     */
    public static void extractJar(InputStream input, File outDir) throws IOException {
        requireNonNull(input, "input == null");
        requireNonNull(outDir, "outDir == null");

        //  A ZipInputStream is used instead of a JarInputStream because the latter
        //  swallows the manifest file rather than returning it as an entry.
        try (ZipInputStream jis = new ZipInputStream(input)) {
            ZipEntry entry;
            while (nonNull((entry = jis.getNextEntry()))) {
                extractJarEntry(jis, outDir, entry);
            }
        }
    }

    /**
     * Extracts a requested entry from a JAR archive file to the specified directory. If
     * the JAR archive contains files with characters that might be illegal on some file
     * systems, those characters are replaced with underline characters, '_'.
     *
     * @param input    An InputStream from the start of a JAR archive. May not be null.
     * @param outDir   The directory to extract the JAR file into. May not be null.
     * @param reqEntry The JAR file entry to extract. May not be null.
     * @throws java.io.IOException if there is any problem extracting the entry.
     */
    public static void extractJar(InputStream input, File outDir, JarEntry reqEntry) throws IOException {
        requireNonNull(input, "input == null");
        requireNonNull(outDir, "outDir == null");
        requireNonNull(reqEntry, "reqEntry == null");

        try (ZipInputStream jis = new ZipInputStream(input)) {
            String reqEntryName = reqEntry.getName();
            String reqDirName = reqEntryName.endsWith("/") ? reqEntryName : reqEntryName + "/";

            ZipEntry entry;
            while (nonNull((entry = jis.getNextEntry()))) {
                //  Look for the requested entry.
                if (entry.getName().equals(reqEntryName) || entry.getName().startsWith(reqDirName))
                    extractJarEntry(jis, outDir, entry);
            }
        }
    }

    /**
     * Extract the particular JAR file entry that is requested.
     *
     * @param jis    An input stream to the JAR file being read.
     * @param outDir The directory to extract the JAR file into.
     * @param entry  The JAR file entry to extract.
     * @throws java.io.IOException if there is any problem extracting the entry.
     */
    private static void extractJarEntry(ZipInputStream jis, File outDir, ZipEntry entry) throws IOException {

        //  Sanitize the file name to remove any potentially illegal characters.
        String name = cleanFileName(entry.getName());

        if (entry.isDirectory()) {
            //  Create the directory.
            File d = ZipUtils.entryFile(outDir, name);
            if (!d.exists())
                d.mkdirs();

        } else {
            //  Make sure that the directory for the file exists.
            File file = ZipUtils.entryFile(outDir, name);
            File dir = file.getParentFile();
            if (dir != null && !dir.exists())
                dir.mkdirs();

            //  Write out the file.
            try (FileOutputStream fos = new FileOutputStream(file)) {
                byte buffer[] = new byte[BUFFER_SIZE];
                int count;
                while ((count = jis.read(buffer)) != -1) {
                    fos.write(buffer, 0, count);
                }
            }
        }
    }

    /**
     * Extracts a JAR archive file to the specified directory. If the JAR archive contains
     * files with characters that might be illegal on some file systems, those characters
     * are replaced with underline characters, '_'.
     *
     * @param jarFile The JAR file to be extracted. May not be null.
     * @param outDir  The directory to extract the JAR file into. May not be null.
     * @throws java.io.IOException if there is any problem extracting the JAR file.
     */
    public static void extractJar(File jarFile, File outDir) throws IOException {
        requireNonNull(jarFile, "jarFile == null");
        requireNonNull(outDir, "outDir == null");

        try (FileInputStream fis = new FileInputStream(jarFile)) {
            extractJar(fis, outDir);
        }
    }

    /**
     * Replace any potentially illegal characters from a file name with '_'.
     *
     * @param name The String to have any potentially illegal characters removed. May not
     *             be null.
     * @return The input string with any potentially illegal characters replaced with '_'.
     */
    public static String cleanFileName(String name) {
        requireNonNull(name, "name == null");
        for (char c : ILLEGAL_CHARACTERS) {
            name = name.replace(c, '_');
        }
        return name;
    }

    /**
     * Returns true if the supplied file name contains characters that are illegal on some
     * file systems.
     *
     * @param name The String to be tested for potentially illegal characters. May not be
     *             null.
     * @return True if the name has any potentially illegal characters, otherwise false.
     */
    public static boolean hasIllegalChars(String name) {
        requireNonNull(name, "name == null");
        for (char c : ILLEGAL_CHARACTERS) {
            if (name.indexOf(c) >= 0)
                return true;
        }
        return false;
    }

}
