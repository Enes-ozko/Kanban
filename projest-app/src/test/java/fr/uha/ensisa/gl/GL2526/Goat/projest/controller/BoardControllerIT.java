package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class BoardControllerIT {

    private WebDriver driver;
    private String host;
    private String port;

    @BeforeAll
    public void setupWebDriver() {
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "9091");

        WebDriverManager.chromedriver().arch64().setup();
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
    public void testListBoardsPage() {
        driver.get(getBaseUrl() + "/boards");

        // Vérifie que la page contient "Boards" dans le titre ou un h1
        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains("Boards") || pageSource.contains("boards"),
                "La page /boards ne contient pas le mot 'Boards'");
    }

    @Test
    public void testCreateBoard() {
        driver.get(getBaseUrl() + "/boards");

        // Trouver le formulaire d'ajout de board (ajuste les sélecteurs selon ton HTML)
        WebElement nameInput = driver.findElement(By.name("name"));
        WebElement descriptionInput = driver.findElement(By.name("description"));
        WebElement submitButton = driver.findElement(By.cssSelector("button[type='submit']"));

        String boardName = "Test Board IT";
        nameInput.sendKeys(boardName);
        descriptionInput.sendKeys("Description IT");
        submitButton.click();

        // Vérifie que la page /boards contient le board créé
        driver.get(getBaseUrl() + "/boards");
        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains(boardName), "Le board créé n'a pas été trouvé sur /boards");
    }

    @Test
    public void testViewBoardPage() {
        // On crée un board en utilisant POST direct (ou on assume qu'il existe)
        String boardId = "1"; // Mettre à jour si nécessaire
        driver.get(getBaseUrl() + "/boards/" + boardId);

        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains("board"), "La page /boards/{id} ne semble pas afficher un board");

        // Vérifie que les colonnes dynamiques sont présentes
        assertTrue(pageSource.contains("To do") || pageSource.contains("Backlog"),
                "Les colonnes par défaut ne sont pas présentes sur la page");
    }


}
