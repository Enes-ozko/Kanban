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
    public void setupWebDriver() throws java.net.MalformedURLException {
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "9091");


        String remoteProperty = System.getProperty("selenium.remote.browser");

        System.out.println("DEBUG: selenium.remote.browser = " + remoteProperty);

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");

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
        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains("Boards") || pageSource.contains("boards"),
                "La page /boards ne contient pas le mot 'Boards'");
    }

    @Test
    public void testCreateBoard() {
        driver.get(getBaseUrl() + "/boards");
        WebElement nameInput = driver.findElement(By.name("name"));
        WebElement descriptionInput = driver.findElement(By.name("description"));
        WebElement submitButton = driver.findElement(By.cssSelector("button[type='submit']"));

        String boardName = "Test Board IT";
        nameInput.sendKeys(boardName);
        descriptionInput.sendKeys("Description IT");
        submitButton.click();

        driver.get(getBaseUrl() + "/boards");
        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains(boardName), "Le board créé n'a pas été trouvé sur /boards");
    }

    @Test
    public void testViewBoardPage() {
        String boardId = "1";
        driver.get(getBaseUrl() + "/boards/" + boardId);

        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains("board"), "La page /boards/{id} ne semble pas afficher un board");
        // Modification ici : "To do" n'existe plus, on cherche "BACKLOG"
        assertTrue(pageSource.contains("BACKLOG"),
                "Les colonnes par défaut ne sont pas présentes sur la page");
    }

}