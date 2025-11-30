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
import io.github.bonigarcia.wdm.WebDriverManager;

import java.time.Duration;
import java.util.concurrent.TimeUnit; // NOUVEAU: Pour la gestion du temps

// IMPORTANT: La classe doit se terminer par 'IT' pour être reconnue comme Test d'Intégration
public class BoardColumnCreationIT {

    private static WebDriver driver;
    private static String baseUrl;
    private static final long TEST_BOARD_ID = 1;

    @BeforeAll
    public static void setupWebDriver() {
        WebDriverManager.chromedriver().setup();
        driver = new ChromeDriver();
        // Le timeout implicite doit être assez long
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));

        String host = System.getProperty("host", "localhost");
        String port = System.getProperty("servlet.port", "9091");
        baseUrl = "http://" + host + ":" + port;
    }

    @AfterAll
    public static void shutdownWebDriver() {
        if (driver != null) {
            driver.quit();
            driver = null;
        }
    }

    @Test
    @DisplayName("IT_01: Le flux de création de colonne doit réussir et la colonne doit s'afficher")
    public void testColumnCreationAndDisplay() {
        final String newColumnName = "IT-Review Column " + System.currentTimeMillis(); // ID unique

        // --- 1. Navigation vers le Board (où il y a le lien de création) ---
        driver.get(baseUrl + "/boards/" + TEST_BOARD_ID);

        // --- 2. Cliquer sur le lien de création de colonne ---
        WebElement createColumnLink = driver.findElement(
                By.xpath("//a[contains(text(), '+ Créer Colonne')]"));
        createColumnLink.click(); // Navigue vers boardcolumn.html

        // --- 3. Saisir le formulaire et soumettre ---

        // Saisie du nom
        driver.findElement(By.name("name")).sendKeys(newColumnName);

        // Soumission du formulaire (bouton) - SÉLECTEUR CORRIGÉ
        driver.findElement(By.xpath("//button[text()='Ajouter la Colonne']")).click();

        // --- 4. Vérification après la redirection (Page du Board) ---

        // Vérifie que la nouvelle colonne est présente (recherche le H3 qui contient le nom)
        // SÉLECTEUR ROBUSTE: utilise 'contains' pour gérer les espaces ou la casse (si possible)
        // et attend 10 secondes pour le chargement.

        WebElement newColumnElement = driver.findElement(
                By.xpath("//div[contains(@class, 'column')]//h3[contains(text(), '" + newColumnName + "')]"));

        assertNotNull(newColumnElement, "La colonne dynamique '" + newColumnName + "' n'a pas été trouvée sur le Board.");
    }
}