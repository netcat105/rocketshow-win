package com.ascargon.rocketshow;

import com.ascargon.rocketshow.composition.Composition;
import com.ascargon.rocketshow.composition.Set;
import com.ascargon.rocketshow.composition.SetComposition;
import com.ascargon.rocketshow.settings.ExampleContent;
import org.junit.jupiter.api.DynamicTest;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestFactory;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The seed files a new unit starts with: the examples (src/main/resources/examples, see ExampleContent) and the
 * designer template (dist/). They only need
 * to work with the latest release, so they are tested as they are instead of keeping them per release. The designer
 * template is also played in DesignerProjectCompatibilityTest.
 */
class SeedFilesTest {

    private final static Path EXAMPLES_PATH = Path.of("src", "main", "resources", "examples");
    private final static Path COMPOSITIONS_PATH = Path.of("dist", "defaults", "compositions");
    private final static Path DESIGNER_TEMPLATE = Path.of("dist", "designer_template.json");

    private static List<Path> getFiles(Path folder, String extension) throws Exception {
        try (Stream<Path> paths = Files.list(folder)) {
            return paths.filter(path -> path.toString().endsWith(extension)).sorted().toList();
        }
    }

    private List<Path> getCompositionFiles() throws Exception {
        return getFiles(COMPOSITIONS_PATH, ".xml");
    }

    private static List<String> getNames(List<Path> files) {
        return files.stream().map(path -> path.getFileName().toString().replaceAll("\\.[a-z]+$", "")).toList();
    }

    @TestFactory
    Stream<DynamicTest> loadsTheExampleCompositions() throws Exception {
        List<Path> compositionFiles = getCompositionFiles();
        assertFalse(compositionFiles.isEmpty());

        return compositionFiles.stream().map(file -> DynamicTest.dynamicTest(file.toString(), () -> {
            List<String> problems = StrictXml.getProblems(file, Composition.class);
            assertTrue(problems.isEmpty(), file + " is not understood by the current version: " + problems);
        }));
    }

    @Test
    void designerTemplateUsesTheExampleCompositions() throws Exception {
        // A composition is named like its file
        List<String> compositionNames = getCompositionFiles().stream()
                .map(path -> path.getFileName().toString().replaceAll("\\.xml$", ""))
                .toList();

        for (JsonNode composition : new ObjectMapper().readTree(DESIGNER_TEMPLATE.toFile()).get("compositions")) {
            String name = composition.get("name").asString();
            assertTrue(compositionNames.contains(name), "The designer template uses the composition '" + name + "', which is not in " + COMPOSITIONS_PATH);
        }
    }

    @TestFactory
    Stream<DynamicTest> loadsTheExamples() throws Exception {
        List<Path> files = new java.util.ArrayList<>(getFiles(EXAMPLES_PATH.resolve("compositions"), ".xml"));
        files.addAll(getFiles(EXAMPLES_PATH.resolve("sets"), ".xml"));
        assertFalse(files.isEmpty());

        return files.stream().map(file -> DynamicTest.dynamicTest(file.toString(), () -> {
            Class<?> type = file.getParent().getFileName().toString().equals("sets") ? Set.class : Composition.class;
            List<String> problems = StrictXml.getProblems(file, type);
            assertTrue(problems.isEmpty(), file + " is not understood by the current version: " + problems);
        }));
    }

    @Test
    void examplesComeWithTheirLightsAndMusic() throws Exception {
        List<Path> compositionFiles = getFiles(EXAMPLES_PATH.resolve("compositions"), ".xml");
        List<String> compositionNames = getNames(compositionFiles);
        List<String> projectNames = getNames(getFiles(EXAMPLES_PATH.resolve("designer"), ".json"));
        List<String> audioFiles = getFiles(EXAMPLES_PATH.resolve("media").resolve("audio"), ".mp3").stream()
                .map(path -> path.getFileName().toString()).toList();

        // Each composition has a designer project of its name with its lights on the same music
        assertEquals(compositionNames, projectNames);

        for (Path compositionFile : compositionFiles) {
            Composition composition = (Composition) jakarta.xml.bind.JAXBContext.newInstance(Composition.class).createUnmarshaller().unmarshal(compositionFile.toFile());
            JsonNode project = new ObjectMapper().readTree(EXAMPLES_PATH.resolve("designer").resolve(composition.getName() + ".json").toFile());

            assertEquals(composition.getName() + ".xml", compositionFile.getFileName().toString());
            assertEquals(composition.getName(), project.get("name").asString());
            assertEquals(1, project.get("compositions").size());

            JsonNode designerComposition = project.get("compositions").get(0);
            assertEquals(composition.getName(), designerComposition.get("name").asString());

            String audioFile = composition.getCompositionFileList().getFirst().getName();
            assertTrue(audioFiles.contains(audioFile), "The music " + audioFile + " is missing");
            assertEquals(audioFile, designerComposition.get("audioFileName").asString());

            // The fixtures send to the universe a new unit gets
            for (JsonNode fixture : project.get("fixtures")) {
                assertEquals(ExampleContent.UNIVERSE_UUID, fixture.get("dmxUniverseUuid").asString());
            }
        }

        // The set plays them all
        Set set = (Set) jakarta.xml.bind.JAXBContext.newInstance(Set.class).createUnmarshaller().unmarshal(EXAMPLES_PATH.resolve("sets").resolve("Examples.xml").toFile());
        assertEquals(compositionNames.stream().sorted().toList(), set.getSetCompositionList().stream().map(SetComposition::getName).sorted().toList());
    }

}
