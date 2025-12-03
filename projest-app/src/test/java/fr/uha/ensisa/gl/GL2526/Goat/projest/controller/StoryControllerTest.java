package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.Select;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class StoryControllerTest {

    private WebDriver driver;
    private String host;
    private String port;

    @BeforeAll
    public void setupWebDriver() {
        host = System.getProperty("host", "localhost");
        // Port standard 8080 (comme dans ton document). Modifie si ton serveur est sur 9091.
        port = System.getProperty("servlet.port", "9091");

        WebDriverManager.chromedriver().setup();
        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");
        driver = new ChromeDriver(options);
    }

    @AfterAll
    public void shutdownWebDriver() {
        if (driver != null) {
            driver.quit();
        }
    }

    private String getBaseUrl() {
        return "http://" + host + ":" + port;
    }

    @Test
    public void testCreateStoryScenario() throws InterruptedException {
        // --- ÉTAPE 1 : CRÉER UN BOARD (Obligatoire car DB vide) ---
        // On va sur la page /boards (correspond à boards.html)
        driver.get(getBaseUrl() + "/boards");

        // Remplissage du formulaire de création de board (boards.html)
        // On utilise les IDs vus dans ton HTML : id="boardName" et id="boardDescription"
        driver.findElement(By.id("boardName")).sendKeys("Projet Alpha");
        driver.findElement(By.id("boardDescription")).sendKeys("Board pour test Selenium");

        // Clic sur le bouton <button type="submit">Create board</button>
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        // Pause technique pour laisser le temps au serveur de traiter
        Thread.sleep(500);

        // --- ÉTAPE 2 : CRÉER LA STORY ---
        // On suppose que le board créé a l'ID 1
        String boardId = "1";

        // On va sur le formulaire de story (story-form.html)
        driver.get(getBaseUrl() + "/boards/" + boardId + "/stories/new");

        // Vérification qu'on est sur la bonne page
        assertTrue(driver.getPageSource().contains("Create story"), "Titre de page incorrect");

        // Remplissage du formulaire (story-form.html)
        // <input type="text" id="storyName" ...>
        driver.findElement(By.id("storyName")).sendKeys("Corriger le bug login");

        // Sélection de la colonne (optionnel, par défaut c'est souvent BACKLOG)
        // <select id="column" ...>
        Select columnSelect = new Select(driver.findElement(By.id("column")));
        // On sélectionne par la valeur visible ou value. Prenons la première dispo.
        // columnSelect.selectByIndex(0);

        // Soumission
        // <button type="submit">Create story</button>
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        // --- ÉTAPE 3 : VÉRIFICATION SUR LE BOARD ---
        Thread.sleep(500);

        // On vérifie qu'on est revenu sur /boards/1
        assertTrue(driver.getCurrentUrl().contains("/boards/" + boardId),
                "Devrait être redirigé vers le board");

        // On vérifie que la story est présente dans le HTML
        // Ton fichier board.html affiche : <div class="story-card" ... th:text="${story.name}">
        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains("Corriger le bug login"),
                "La story n'apparaît pas sur le board !");
    }
}