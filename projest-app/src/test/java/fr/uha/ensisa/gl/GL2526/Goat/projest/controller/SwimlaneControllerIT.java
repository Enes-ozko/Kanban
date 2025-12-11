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
        return "http://" + host + ":" + port;
    }

    @Test
    @DisplayName("IT_Swimlane: full lifecycle create -> edit page -> rename -> delete")
    public void testSwimlaneLifecycle() throws Exception {
        // 1. Create a board
        driver.get(getBaseUrl() + "/boards");

        String boardName = "IT Swimlane Board " + System.currentTimeMillis();
        WebElement boardNameInput = driver.findElement(By.id("boardName"));
        boardNameInput.sendKeys(boardName);
        driver.findElement(By.id("boardDescription")).sendKeys("Board for swimlane IT test");

        driver.findElement(By.cssSelector("button[type='submit']")).click();
        Thread.sleep(800);

        // If still on /boards, click the created board card
        if (driver.getCurrentUrl().endsWith("/boards")) {
            WebElement boardCard = driver.findElement(
                    By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]")
            );
            boardCard.click();
            Thread.sleep(500);
        }

        String currentUrl = driver.getCurrentUrl();
        assertTrue(currentUrl.contains("/boards/"), "Should be on a board page");

        // 2. Create a swimlane via the form on the board page
        String laneName = "QA Lane";
        WebElement laneNameInput = driver.findElement(
                By.cssSelector("form[action*='/swimlanes'] input[name='name']"));
        laneNameInput.sendKeys(laneName);
        driver.findElement(By.cssSelector("form[action*='/swimlanes'] button[type='submit']")).click();

        Thread.sleep(800);
        assertTrue(driver.getPageSource().contains(laneName), "Swimlane name should appear on the board");

        // 3. Go to the swimlane edit page using the ✎ link
        WebElement editLaneLink = driver.findElement(
                By.xpath("//div[contains(@class,'lane-cell')]//span[contains(text(), '" + laneName + "')]/ancestor::div[contains(@class,'lane-cell')]//a[contains(@class,'story-btn-edit')]")
        );
        editLaneLink.click();

        Thread.sleep(500);
        assertTrue(driver.getCurrentUrl().contains("/swimlanes/edit/"), "Should be on the swimlane edit page");

        // 4. Rename the swimlane and save
        WebElement editNameInput = driver.findElement(By.id("name"));
        String newLaneName = "Renamed Lane";
        editNameInput.clear();
        editNameInput.sendKeys(newLaneName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(800);
        String boardPage = driver.getPageSource();
        assertTrue(boardPage.contains(newLaneName), "Updated swimlane name should be visible on the board");
        assertFalse(boardPage.contains(laneName), "Old swimlane name should not remain");

        // 5. Delete the swimlane using the × button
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
        assertFalse(afterDelete.contains(newLaneName), "Swimlane should be deleted from the board page");
    }
}
