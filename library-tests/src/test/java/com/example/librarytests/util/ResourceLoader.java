package com.example.librarytests.util;

import java.io.IOException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Utility class for loading expected-JSON template files from the test classpath.
 *
 * Files are stored in:
 *   src/test/resources/expected/phase5/...
 *   src/test/resources/expected/phase6/...
 *
 * This mirrors the BOOST pattern where expected JSON files live under:
 *   src/test/resources/.../features/edc/expected/subjectdetails/D169DC00111_SUBJECTS.json
 */
public class ResourceLoader {

    /**
     * Loads a classpath resource as a String.
     *
     * @param classpathPath  e.g. "expected/phase5/create-book-response.json"
     */
    public static String load(String classpathPath) {
        URL url = ResourceLoader.class.getClassLoader().getResource(classpathPath);
        if (url == null) {
            throw new IllegalArgumentException(
                    "Classpath resource not found: " + classpathPath +
                    "\nMake sure the file exists under src/test/resources/" + classpathPath);
        }
        try {
            return Files.readString(Path.of(url.toURI()));
        } catch (Exception e) {
            throw new RuntimeException("Failed to read classpath resource: " + classpathPath, e);
        }
    }
}

