package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import io.github.bonigarcia.wdm.WebDriverManager;

import java.time.Duration;
import java.util.List;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class BoardColumnCreationIT {

    private WebDriver driver;
    private String host;
    private String port;

    @BeforeAll
    public void setupWebDriver() throws Exception {
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "9091");

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");

        WebDriverManager.chromedriver().setup();
        driver = new org.openqa.selenium.chrome.ChromeDriver(options);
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
    @DisplayName("IT_01: Création d'une colonne dans un board")
    public void testColumnCreationAndDisplay() throws InterruptedException {
        // Générer un nom de board unique
        String uniqueBoardName = "IT Board " + System.currentTimeMillis();

        // 1️⃣ Créer le board
        driver.get(getBaseUrl() + "/boards");
        driver.findElement(By.name("name")).sendKeys(uniqueBoardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        // 2️⃣ Vérifier que le board apparaît
        List<WebElement> boards = driver.findElements(
                By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + uniqueBoardName + "')]]")
        );

        Assertions.assertFalse(boards.isEmpty(), "Le board créé n'a pas été trouvé sur /boards");

        WebElement boardCard = boards.get(0);
        boardCard.click();

        // 3️⃣ Créer une colonne
        driver.findElement(By.xpath("//a[contains(@href, '/columns/new')]")).click();

        final String newColumnName = "Ma Colonne Test";
        driver.findElement(By.name("name")).sendKeys(newColumnName);
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        // 4️⃣ Vérifier que la colonne est visible
        List<WebElement> columns = driver.findElements(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + newColumnName + "')]")
        );

        Assertions.assertFalse(columns.isEmpty(),
                "La colonne '" + newColumnName + "' n'a pas été trouvée sur la page du Board.");
    }
}
