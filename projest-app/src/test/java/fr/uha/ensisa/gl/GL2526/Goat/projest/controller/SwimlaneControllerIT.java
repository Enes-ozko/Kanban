package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class SwimlaneControllerIT {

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
            driver = new ChromeDriver(options);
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
    @DisplayName("IT_Swimlane: full lifecycle create -> edit page -> rename -> delete")
    public void testSwimlaneLifecycle() throws Exception {
        driver.get(getBaseUrl() + "/boards");

        String boardName = "IT Swimlane Board " + System.currentTimeMillis();
        WebElement boardNameInput = driver.findElement(By.id("boardName"));
        boardNameInput.sendKeys(boardName);
        driver.findElement(By.id("boardDescription")).sendKeys("Board for swimlane IT test");

        driver.findElement(By.cssSelector("button[type='submit']")).click();
        Thread.sleep(800);

        if (driver.getCurrentUrl().endsWith("/boards")) {
            WebElement boardCard = driver.findElement(
                    By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]")
            );
            boardCard.click();
            Thread.sleep(500);
        }

        String currentUrl = driver.getCurrentUrl();
        assertTrue(currentUrl.contains("/boards/"));

        String laneName = "QA Lane";
        WebElement laneNameInput = driver.findElement(
                By.cssSelector("form[action*='/swimlanes'] input[name='name']"));
        laneNameInput.sendKeys(laneName);
        driver.findElement(By.cssSelector("form[action*='/swimlanes'] button[type='submit']")).click();

        Thread.sleep(800);
        assertTrue(driver.getPageSource().contains(laneName));

        WebElement editLaneLink = driver.findElement(
                By.xpath("//div[contains(@class,'lane-cell')]//span[contains(text(), '" + laneName + "')]/ancestor::div[contains(@class,'lane-cell')]//a[contains(@class,'story-btn-edit')]")
        );
        editLaneLink.click();

        Thread.sleep(500);
        assertTrue(driver.getCurrentUrl().contains("/swimlanes/edit/"));

        WebElement editNameInput = driver.findElement(By.id("name"));
        String newLaneName = "Renamed Lane";
        editNameInput.clear();
        editNameInput.sendKeys(newLaneName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(800);
        String boardPage = driver.getPageSource();
        assertTrue(boardPage.contains(newLaneName));
        assertFalse(boardPage.contains(laneName));

        WebElement deleteButton = driver.findElement(
                By.xpath("//div[contains(@class,'lane-cell')]//span[contains(text(), '" + newLaneName + "')]/ancestor::div[contains(@class,'lane-cell')]//button[contains(@class,'story-btn-delete')]")
        );
        deleteButton.click();

        try {
            driver.switchTo().alert().accept();
        } catch (Exception ignored) {
        }

        Thread.sleep(800);
        String afterDelete = driver.getPageSource();
        assertFalse(afterDelete.contains(newLaneName));
    }
}