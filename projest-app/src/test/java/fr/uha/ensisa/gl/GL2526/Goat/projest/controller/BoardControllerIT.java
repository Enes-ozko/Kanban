package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import static org.junit.jupiter.api.Assertions.*;

import java.time.Duration;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class BoardControllerIT {

    private WebDriver driver;

    @BeforeAll
    public void setupWebDriver() throws Exception {
        String remoteProperty = System.getProperty("selenium.remote.browser");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");

        if (remoteProperty != null && "true".equalsIgnoreCase(remoteProperty)) {
            driver = new org.openqa.selenium.remote.RemoteWebDriver(
                    new java.net.URL("http://selenium:4444"),
                    options
            );
        } else {
            WebDriverManager.chromedriver().setup();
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
        String currentHost = System.getProperty("host", "localhost");
        String currentPort = System.getProperty("servlet.port", "9091");
        return "http://" + currentHost + ":" + currentPort;
    }

    @Test
    @DisplayName("IT_Board: Affichage de la page de liste des Boards")
    public void testListBoardsPage() {
        driver.get(getBaseUrl() + "/boards");
        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains("Boards") || pageSource.contains("boards"));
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

        Assertions.assertNotNull(boardElement);
    }

    @Test
    @DisplayName("IT_Board: Affichage de la page du Board (ID 1)")
    public void testViewBoardPage() {
        String boardId = "1";
        driver.get(getBaseUrl() + "/boards/" + boardId);

        String pageSource = driver.getPageSource();

        assertTrue(pageSource.contains("board"));
        assertTrue(pageSource.contains("BACKLOG"));
    }
}