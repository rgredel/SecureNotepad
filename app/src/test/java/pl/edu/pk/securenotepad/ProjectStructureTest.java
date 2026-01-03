package pl.edu.pk.securenotepad;

import org.junit.Test;

import java.io.File;

import static org.junit.Assert.assertTrue;

/**
 * Test weryfikujący poprawność struktury pakietów projektu.
 * Sprawdza czy wszystkie wymagane katalogi zostały utworzone.
 */
public class ProjectStructureTest {

    private static final String BASE_PATH = "app/src/main/java/pl/edu/pk/securenotepad/";

    @Test
    public void testDataCryptoPackageExists() {
        File packageDir = new File(BASE_PATH + "data/crypto");
        assertTrue("Pakiet data.crypto powinien istnieć",
                   packageDir.exists() || packageExistsInClasspath("pl.edu.pk.securenotepad.data.crypto"));
    }

    @Test
    public void testDataModelPackageExists() {
        File packageDir = new File(BASE_PATH + "data/model");
        assertTrue("Pakiet data.model powinien istnieć",
                   packageDir.exists() || packageExistsInClasspath("pl.edu.pk.securenotepad.data.model"));
    }

    @Test
    public void testDataRepositoryPackageExists() {
        File packageDir = new File(BASE_PATH + "data/repository");
        assertTrue("Pakiet data.repository powinien istnieć",
                   packageDir.exists() || packageExistsInClasspath("pl.edu.pk.securenotepad.data.repository"));
    }

    @Test
    public void testUiMainPackageExists() {
        File packageDir = new File(BASE_PATH + "ui/main");
        assertTrue("Pakiet ui.main powinien istnieć",
                   packageDir.exists() || packageExistsInClasspath("pl.edu.pk.securenotepad.ui.main"));
    }

    @Test
    public void testUtilPackageExists() {
        File packageDir = new File(BASE_PATH + "util");
        assertTrue("Pakiet util powinien istnieć",
                   packageDir.exists() || packageExistsInClasspath("pl.edu.pk.securenotepad.util"));
    }

    private boolean packageExistsInClasspath(String packageName) {
        String path = packageName.replace('.', '/');
        return ProjectStructureTest.class.getClassLoader().getResource(path) != null;
    }
}

