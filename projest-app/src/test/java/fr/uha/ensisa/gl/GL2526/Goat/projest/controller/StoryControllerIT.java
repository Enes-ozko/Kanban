package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class StoryControllerIT {

    private WebDriver driver;
    private String host;
    private String port;

    @BeforeAll
    public void setupWebDriver() throws java.net.MalformedURLException {
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "9091");


        String remoteProperty = System.getProperty("selenium.remote.browser");

        System.out.println("DEBUG: selenium.remote.browser = " + remoteProperty);

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--headless"); // Exécuter en mode headless
        options.addArguments("--no-sandbox"); // Bonnes pratiques pour l'IT
        options.addArguments("--disable-dev-shm-usage"); // Bonnes pratiques pour l'IT

        if (remoteProperty != null && "true".equalsIgnoreCase(remoteProperty)) {
            System.out.println("DEBUG: Running in REMOTE mode (GitLab)");
            driver = new org.openqa.selenium.remote.RemoteWebDriver(
                    new java.net.URL("http://selenium:4444"),
                    options
            );
        } else {
            System.out.println("DEBUG: Running in LOCAL mode");
            io.github.bonigarcia.wdm.WebDriverManager.chromedriver().setup();
            driver = new org.openqa.selenium.chrome.ChromeDriver(options);
        }

        // Attente implicite de 10 secondes pour tous les findElement
        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(10));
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
    public void testFullStoryLifecycle() throws InterruptedException {
        // 1. CRÉATION DU BOARD
        driver.get(getBaseUrl() + "/boards");

        WebElement nameInput = driver.findElement(By.id("boardName"));
        nameInput.sendKeys("Projet Selenium Full");
        driver.findElement(By.id("boardDescription")).sendKeys("Board test cycle de vie story");

        driver.findElement(By.cssSelector("button[type='submit']")).click();
        Thread.sleep(800);

        if (driver.getCurrentUrl().endsWith("/boards")) {
            driver.findElement(By.className("board-card")).click();
            Thread.sleep(500);
        }

        String currentUrl = driver.getCurrentUrl();
        assertTrue(currentUrl.contains("/boards/"), "Devrait être sur une page de board");
        String boardId = currentUrl.substring(currentUrl.lastIndexOf("/") + 1);

        driver.get(getBaseUrl() + "/boards/" + boardId + "/stories/new");

        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains("Create a story") || pageSource.contains("Create Story") || pageSource.contains("Edit Story"),
                "Titre de page incorrect");

        driver.findElement(By.id("name")).sendKeys("Story Originale");

        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(800);

        // Vérification présence
        assertTrue(driver.getPageSource().contains("Story Originale"),
                "La story créée devrait être visible");

        WebElement editBtn = driver.findElement(By.cssSelector(".story-card .story-btn-edit"));
        editBtn.click();

        Thread.sleep(500);
        assertTrue(driver.getCurrentUrl().contains("/edit"), "Devrait être sur l'URL d'édition");

        WebElement editNameInput = driver.findElement(By.id("name")); // Ici c'était déjà bon
        editNameInput.clear();
        editNameInput.sendKeys("Story Modifiée");
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(800);

        String boardPageSource = driver.getPageSource();
        assertTrue(boardPageSource.contains("Story Modifiée"), "Nom mis à jour attendu");
        assertFalse(boardPageSource.contains("Story Originale"), "Ancien nom ne doit plus être là");

        WebElement deleteBtn = driver.findElement(By.cssSelector(".story-card .story-btn-delete"));
        deleteBtn.click();

        try {
            driver.switchTo().alert().accept();
        } catch (Exception e) {
        }

        Thread.sleep(800);

        assertFalse(driver.getPageSource().contains("Story Modifiée"),
                "La story devrait être supprimée");
    }
}