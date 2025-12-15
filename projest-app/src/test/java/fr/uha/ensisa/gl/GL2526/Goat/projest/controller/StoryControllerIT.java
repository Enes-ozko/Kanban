package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class StoryControllerIT {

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
    public void testFullStoryLifecycle() throws InterruptedException {
        driver.get(getBaseUrl() + "/boards");

        WebElement nameInput = driver.findElement(By.id("boardName"));
        nameInput.sendKeys("Projet Selenium Full");
        driver.findElement(By.id("boardDescription")).sendKeys("Board test cycle de vie story");

        driver.findElement(By.cssSelector("button[type='submit']")).click();
        Thread.sleep(800);

        if (driver.getCurrentUrl().endsWith("/boards")) {
            driver.findElement(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), 'Projet Selenium Full')]]")).click();
            Thread.sleep(500);
        }

        String currentUrl = driver.getCurrentUrl();
        assertTrue(currentUrl.contains("/boards/"));
        String boardId = currentUrl.substring(currentUrl.lastIndexOf("/") + 1);

        driver.get(getBaseUrl() + "/boards/" + boardId + "/stories/new");

        String pageSource = driver.getPageSource();
        assertTrue(pageSource.contains("Create a story") || pageSource.contains("Create Story") || pageSource.contains("Edit Story"));

        driver.findElement(By.id("name")).sendKeys("Story Originale");
        driver.findElement(By.id("description")).sendKeys("Description initiale");

        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(800);

        assertTrue(driver.getPageSource().contains("Story Originale"));

        WebElement viewBtnCreate = driver.findElement(By.cssSelector(".story-card .story-btn-view"));
        assertEquals("Description initiale", viewBtnCreate.getAttribute("data-desc"));

        WebElement editBtn = driver.findElement(By.cssSelector(".story-card .story-btn-edit"));
        editBtn.click();

        Thread.sleep(500);
        assertTrue(driver.getCurrentUrl().contains("/edit"));

        WebElement editNameInput = driver.findElement(By.id("name"));
        editNameInput.clear();
        editNameInput.sendKeys("Story Modifiée");

        WebElement editDescInput = driver.findElement(By.id("description"));
        assertEquals("Description initiale", editDescInput.getAttribute("value"));

        editDescInput.clear();
        editDescInput.sendKeys("Description mise à jour");

        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(800);

        String boardPageSource = driver.getPageSource();
        assertTrue(boardPageSource.contains("Story Modifiée"));
        assertFalse(boardPageSource.contains("Story Originale"));

        WebElement viewBtnUpdate = driver.findElement(By.cssSelector(".story-card .story-btn-view"));
        assertEquals("Description mise à jour", viewBtnUpdate.getAttribute("data-desc"));

        WebElement deleteBtn = driver.findElement(By.cssSelector(".story-card .story-btn-delete"));
        deleteBtn.click();

        try {
            driver.switchTo().alert().accept();
        } catch (Exception e) {
        }

        Thread.sleep(800);

        assertFalse(driver.getPageSource().contains("Story Modifiée"));
    }

    @Test
    @DisplayName("IT_Story_DnD: Vérifie le déplacement d'une story par Drag and Drop")
    public void testStoryMove_DragAndDrop() throws InterruptedException {
        driver.get(getBaseUrl() + "/boards");
        String boardName = "DnD Board " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        driver.findElement(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]")).click();

        driver.findElement(By.xpath("//a[contains(@href, '/stories/new')]")).click();
        driver.findElement(By.name("name")).sendKeys("Story Moving");
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(1000);

        WebElement sourceColumnList = driver.findElement(By.xpath("(//div[contains(@class, 'story-list')])[1]"));
        WebElement storyCard = sourceColumnList.findElement(By.xpath(".//div[contains(@class, 'story-card') and .//span[contains(text(), 'Story Moving')]]"));

        WebElement targetColumnList = driver.findElement(By.xpath("(//div[contains(@class, 'story-list')])[2]"));

        String dndScript =
                "var src=arguments[0], tgt=arguments[1];" +
                        "var dataTransfer = {" +
                        "   dropEffect: '', effectAllowed: 'all', files: [], items: {}, types: []," +
                        "   setData: function(format, data) { this.items[format] = data; this.types.push(format); }," +
                        "   getData: function(format) { return this.items[format]; }," +
                        "   clearData: function(format) {}" +
                        "};" +
                        "var emit = function(event, target) {" +
                        "   var evt = document.createEvent('Event');" +
                        "   evt.initEvent(event, true, false);" +
                        "   evt.dataTransfer = dataTransfer;" +
                        "   target.dispatchEvent(evt);" +
                        "};" +
                        "emit('dragstart', src);" +
                        "emit('dragenter', tgt);" +
                        "emit('dragover', tgt);" +
                        "emit('drop', tgt);" +
                        "emit('dragend', src);";

        ((JavascriptExecutor)driver).executeScript(dndScript, storyCard, targetColumnList);

        Thread.sleep(1000);

        WebElement movedStory = targetColumnList.findElement(By.xpath(".//div[contains(@class, 'story-card') and .//span[contains(text(), 'Story Moving')]]"));

        assertNotNull(movedStory);

        boolean existsInSource = !sourceColumnList.findElements(By.xpath(".//div[contains(@class, 'story-card') and .//span[contains(text(), 'Story Moving')]]")).isEmpty();
        assertFalse(existsInSource);
    }
}