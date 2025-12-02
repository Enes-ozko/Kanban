package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import io.github.bonigarcia.wdm.WebDriverManager;

import java.time.Duration;

public class BoardColumnCreationIT {

    private static WebDriver driver;
    private static String baseUrl;
    private static final long TEST_BOARD_ID = 1;
    private static final long VISUAL_WAIT_TIME_MS = 10000; // 10 secondes

    @BeforeAll
    public static void setupWebDriver() {
        WebDriverManager.chromedriver().setup();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");

        driver = new ChromeDriver(options);
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));

        String host = System.getProperty("host", "localhost");
        String port = System.getProperty("servlet.port", "9091");
        baseUrl = "http://" + host + ":" + port;
    }

    @AfterAll
    public static void shutdownWebDriver() {
        try {
            System.out.println("Test réussi. Maintien de la fenêtre Chrome pendant 10 secondes.");
            Thread.sleep(VISUAL_WAIT_TIME_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    @Test
    @DisplayName("IT_01: Le flux de création de colonne doit réussir et la colonne doit s'afficher")
    public void testColumnCreationAndDisplay() {

        // --- DÉLAI D'ATTENTE DU SERVEUR ---
        try {
            System.out.println("Attente de 5 secondes pour le démarrage du serveur...");
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        final String newColumnName = "Nouvelle Colonne de Test";

        driver.get(baseUrl + "/boards/" + TEST_BOARD_ID);

        // --- 2. Cliquer sur le lien de création de colonne (Recherche le texte ANGLAIS exact) ---
        WebElement createColumnLink = driver.findElement(
                By.xpath("//a[contains(text(), 'Create column')]"));
        createColumnLink.click();

        // --- 3. Saisir le formulaire et soumettre (BoardColumn.html) ---
        // Saisie du nom
        driver.findElement(By.name("name")).sendKeys(newColumnName);
        // Soumission (Bouton 'Add column')
        driver.findElement(By.xpath("//button[text()='Add column']")).click(); // NOUVEAU

        // --- 4. Vérification après la redirection vers le Board ---

        WebElement newColumnElement = driver.findElement(
                By.xpath("//div[contains(@class, 'column')]//h3[contains(text(), '" + newColumnName + "')]"));

        assertNotNull(newColumnElement, "La colonne dynamique '" + newColumnName + "' n'a pas été trouvée sur le Board.");

        // Le délai visuel est géré par @AfterAll
    }
}