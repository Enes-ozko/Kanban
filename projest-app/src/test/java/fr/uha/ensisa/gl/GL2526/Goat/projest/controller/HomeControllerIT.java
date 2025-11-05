package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * C'est le code de la Page 15, adapté pour JUnit 5 et ton projet.
 */
public class HomeControllerIT {

    public static WebDriver driver;
    private static String host;
    private static String port;

    public static String getBaseUrl() {
        return "http://" + host + ":" + port;
    }

    @BeforeAll
    public static void setupWebDriver() {
        if (driver != null) return;
        // Récupère les ports définis dans le pom.xml
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "8080");

        WebDriverManager.chromedriver().setup();

        // Configuration pour faire tourner Chrome sans tête (plus rapide)
        // Si tu veux VOIR le navigateur s'ouvrir, commente les 3 lignes 'options'
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless"); // Mode sans interface graphique
        options.addArguments("--disable-gpu"); // Nécessaire pour le mode headless

        driver = new ChromeDriver(options);
    }

    @AfterAll
    public static void shutdownWebDriver() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    @Test
    public void testNameParameter() {
        String testName = "testname";
        // Le navigateur visite la page
        driver.get(getBaseUrl() + "/hello?name=" + testName);

        // On vérifie que le mot "testname" est bien dans le code source de la page
        assertTrue(driver.getPageSource().contains(testName),
                "Le nom '" + testName + "' n'a pas été trouvé dans la page.");
    }

    @Test
    public void testDefaultParameter() {
        // Le navigateur visite la page
        driver.get(getBaseUrl() + "/hello");

        // On vérifie que le mot "World" (valeur par défaut) est bien là
        assertTrue(driver.getPageSource().contains("World"),
                "Le mot 'World' par défaut n'a pas été trouvé dans la page.");
    }
}
