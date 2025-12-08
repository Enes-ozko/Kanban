package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions; // Ajout
import org.openqa.selenium.support.ui.WebDriverWait; // Ajout

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;
import java.util.List;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class BoardControllerIT {

    private WebDriver driver;
    private String host;
    private String port;

    @BeforeAll
    public void setupWebDriver() throws Exception {
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "9091");

        String remoteProperty = System.getProperty("selenium.remote.browser");
        System.out.println("DEBUG: selenium.remote.browser = " + remoteProperty);

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");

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

        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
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
    @DisplayName("IT_Board: Affichage de la page de liste des Boards")
    public void testListBoardsPage() {
        driver.get(getBaseUrl() + "/boards");
        String pageSource = driver.getPageSource();
        // Vérifie la présence du titre principal "Boards" (ou boards en minuscule)
        assertTrue(pageSource.contains("Boards") || pageSource.contains("boards"),
                "La page /boards ne contient pas le mot 'Boards'");
    }

    @Test
    @DisplayName("IT_Board: La création de Board doit fonctionner et être visible dans la liste")
    public void testCreateBoard() {
        driver.get(getBaseUrl() + "/boards");


        String boardName = "Test Board IT " + System.currentTimeMillis();


        WebElement nameInput = driver.findElement(By.name("name"));
        WebElement descriptionInput = driver.findElement(By.name("description"));
        WebElement submitButton = driver.findElement(By.cssSelector("button[type='submit']"));

        nameInput.sendKeys(boardName);
        descriptionInput.sendKeys("Description IT");
        submitButton.click();


        By boardCardLocator = By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]");


        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        WebElement boardElement = wait.until(
                ExpectedConditions.presenceOfElementLocated(boardCardLocator)
        );


        Assertions.assertNotNull(boardElement,
                "Le board créé n'a pas été trouvé sur /boards. Nom cherché: " + boardName);
    }

    @Test
    @DisplayName("IT_Board: Affichage de la page du Board (ID 1)")
    public void testViewBoardPage() {

        String boardId = "1";
        driver.get(getBaseUrl() + "/boards/" + boardId);

        String pageSource = driver.getPageSource();

        assertTrue(pageSource.contains("board"), "La page /boards/{id} ne semble pas afficher un board");


        assertTrue(pageSource.contains("BACKLOG"),
                "La colonne BACKLOG n'est pas présente sur la page");
    }

}