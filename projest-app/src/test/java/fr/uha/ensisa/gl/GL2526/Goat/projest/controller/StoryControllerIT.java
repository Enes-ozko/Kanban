package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.Select;

import java.net.MalformedURLException;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class StoryControllerIT {

    //blabla
    private WebDriver driver;
    private String host;
    private String port;

    @BeforeAll
    public void setupWebDriver() throws java.net.MalformedURLException {
        host = System.getProperty("host", "localhost");
        port = System.getProperty("servlet.port", "9091"); // Ensure this matches your server port

        // 1. Get the property passed from GitLab CI
        String remoteProperty = System.getProperty("selenium.remote.browser");

        // Debugging: Print to console to see what's happening in GitLab logs
        System.out.println("DEBUG: selenium.remote.browser = " + remoteProperty);

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--remote-allow-origins=*");

        // 2. Robust check: Check if property exists AND is "true"
        if (remoteProperty != null && "true".equalsIgnoreCase(remoteProperty)) {
            System.out.println("DEBUG: Running in REMOTE mode (GitLab)");
            // Connect to the 'selenium' service defined in .gitlab-ci.yml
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
    public void testCreateStoryScenario() throws InterruptedException {
        driver.get(getBaseUrl() + "/boards");

        driver.findElement(By.id("boardName")).sendKeys("Projet Alpha");
        driver.findElement(By.id("boardDescription")).sendKeys("Board pour test Selenium");

        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(500);

        String boardId = "1";

        driver.get(getBaseUrl() + "/boards/" + boardId + "/stories/new");

        assertTrue(driver.getPageSource().contains("Create story"), "Titre de page incorrect");

        driver.findElement(By.id("storyName")).sendKeys("Corriger le bug login");

        Select columnSelect = new Select(driver.findElement(By.id("column")));

        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(500);

        assertTrue(driver.getCurrentUrl().contains("/boards/" + boardId),
                "Devrait être redirigé vers le board");

        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains("Corriger le bug login"),
                "La story n'apparaît pas sur le board !");
    }
}