package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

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

        String remoteProperty = System.getProperty("selenium.remote.browser");
        if (remoteProperty != null && "true".equalsIgnoreCase(remoteProperty)) {
            driver = new org.openqa.selenium.remote.RemoteWebDriver(
                    new java.net.URL("http://selenium:4444"), options);
        } else {
            io.github.bonigarcia.wdm.WebDriverManager.chromedriver().setup();
            driver = new org.openqa.selenium.chrome.ChromeDriver(options);
        }

        driver.manage().timeouts().implicitlyWait(Duration.ofSeconds(5));
        driver.manage().window().maximize();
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

    // --- UTILITAIRE : Trouve la zone de drop via le Header ---
    private WebElement getStoryListByColumnName(String columnName) {
        WebElement headerTitle = driver.findElement(By.xpath(
                "//div[contains(@class, 'column-title') and contains(text(), '" + columnName + "')]"
        ));
        WebElement headerCell = headerTitle.findElement(By.xpath("./ancestor::div[contains(@class, 'column-header-cell')]"));
        String columnId = headerCell.getAttribute("data-column-id");
        return driver.findElement(By.cssSelector(".story-list[data-column-id='" + columnId + "']"));
    }

    // --- UTILITAIRE : Création de colonne ---
    private void createColumnSafe(String name) {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@href, '/columns/new')]")));
        btn.click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).sendKeys(name);
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + name + "')]")
        ));
    }

    // --- UTILITAIRE : Création de story ---
    private void createStoryInBacklog(String storyTitle, WebDriverWait wait) {
        String currentUrl = driver.getCurrentUrl();
        String boardId = currentUrl.substring(currentUrl.lastIndexOf('/') + 1);

        wait.until(ExpectedConditions.elementToBeClickable(
                By.xpath("//a[contains(@class, 'btn-primary') and contains(@href, '/stories/new')]")
        )).click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).sendKeys(storyTitle);
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        wait.until(ExpectedConditions.urlContains("/boards/" + boardId));

        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'story-card') and .//span[contains(text(), '" + storyTitle + "')]]")
        ));
    }

    // --- UTILITAIRE : Drag & Drop ---
    private void dragAndDropStory(WebElement storyElement, WebElement targetList) throws InterruptedException {
        JavascriptExecutor js = (JavascriptExecutor) driver;
        js.executeScript("arguments[0].scrollIntoView({block: 'center'});", targetList);

        String dndScript =
                "var src = arguments[0]; var tgt = arguments[1];" +
                        "var dataTransfer = new DataTransfer();" +
                        "var emit = function(event, element) {" +
                        "    var evt = new MouseEvent(event, {bubbles: true, cancelable: true, view: window, clientX: 0, clientY: 0});" +
                        "    evt.dataTransfer = dataTransfer;" +
                        "    element.dispatchEvent(evt);" +
                        "};" +
                        "emit('dragstart', src);" +
                        "emit('dragenter', tgt);" +
                        "emit('dragover', tgt);" +
                        "emit('drop', tgt);" +
                        "emit('dragend', src);";

        js.executeScript(dndScript, storyElement, targetList);
        Thread.sleep(1000);
    }

    // --- IT_01 ---
    @Test
    @DisplayName("IT_01: Création et Affichage")
    public void testColumnCreationAndDisplay() throws InterruptedException {
        driver.get(getBaseUrl() + "/boards");
        String uniqueBoardName = "IT Board 1 " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(uniqueBoardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        // CORRECTION: Retrouver et cliquer la carte APRÈS la redirection
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + uniqueBoardName + "')]]"))).click();

        createColumnSafe("Ma Colonne Test");
        Assertions.assertNotNull(driver.findElement(By.xpath("//div[contains(@class, 'column-title') and contains(text(), 'Ma Colonne Test')]")));
    }

    // --- IT_02 ---
    @Test
    @DisplayName("IT_02: Edition et Suppression")
    public void testColumnLifecycle_EditAndDelete() throws InterruptedException {
        driver.get(getBaseUrl() + "/boards");
        String boardName = "IT Lifecycle " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]"))).click();

        createColumnSafe("ColOriginale");

        WebElement editBtn = driver.findElement(By.xpath("//div[contains(@class, 'column-title') and contains(text(), 'ColOriginale')]/following::div//a[contains(text(), 'Edit')]"));
        editBtn.click();

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).clear();
        driver.findElement(By.name("name")).sendKeys("ColModifiee");
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), 'ColModifiee')]")
        ));

        WebElement deleteBtn = driver.findElement(By.xpath("//div[contains(@class, 'column-title') and contains(text(), 'ColModifiee')]/following::div//button[contains(text(), 'DELETE')]"));
        deleteBtn.click();
        try { driver.switchTo().alert().accept(); } catch (Exception e) {}

        wait.until(ExpectedConditions.invisibilityOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), 'ColModifiee')]")
        ));

        Assertions.assertFalse(driver.getPageSource().contains("ColModifiee"));
    }

    // --- IT_03 (CORRIGÉ) ---
    @Test
    @DisplayName("IT_03: Déplacement de colonne par Drag and Drop")
    public void testColumnMove_DragAndDrop() throws InterruptedException {
        driver.get(getBaseUrl() + "/boards");
        String boardName = "DnD Cols " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        // CORRECTION: Retrouver et cliquer la carte APRÈS la redirection
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]"))).click();

        createColumnSafe("Col A");
        createColumnSafe("Col B");

        wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//div[contains(@class, 'column-title') and contains(text(), 'Col A')]")));
        wait.until(ExpectedConditions.presenceOfElementLocated(By.xpath("//div[contains(@class, 'column-title') and contains(text(), 'Col B')]")));

        // CORRECTION : Trouver directement les parents .column-header-cell (éléments draggable)
        WebElement headerA = driver.findElement(By.xpath(
                "//div[contains(@class, 'column-header-cell') and .//div[contains(@class, 'column-title') and contains(text(), 'Col A')]]"
        ));

        WebElement headerB = driver.findElement(By.xpath(
                "//div[contains(@class, 'column-header-cell') and .//div[contains(@class, 'column-title') and contains(text(), 'Col B')]]"
        ));

        JavascriptExecutor js = (JavascriptExecutor) driver;
        String dndScript = "var src=arguments[0], tgt=arguments[1]; var dt=new DataTransfer(); var evt=new MouseEvent('dragstart', {bubbles:true}); evt.dataTransfer=dt; src.dispatchEvent(evt);" +
                "var evt2=new MouseEvent('drop', {bubbles:true}); evt2.dataTransfer=dt; tgt.dispatchEvent(evt2);" +
                "var evt3=new MouseEvent('dragend', {bubbles:true}); src.dispatchEvent(evt3);";

        js.executeScript(dndScript, headerA, headerB);
        Thread.sleep(1000);
    }

    // --- IT_04 ---
    @Test
    @DisplayName("IT_04: Cycle de Vie des Colonnes Split")
    public void testSplitColumnLifecycle() throws InterruptedException {
        driver.get(getBaseUrl() + "/boards");
        String boardName = "IT Split " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]"))).click();

        String baseName = "Code Review";

        driver.findElement(By.xpath("//a[contains(@href, '/columns/new')]")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).sendKeys(baseName);
        driver.findElement(By.name("isSplit")).click();
        driver.findElement(By.name("maxStories")).clear();
        driver.findElement(By.name("maxStories")).sendKeys("3");
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + baseName + "')]")
        ));

        WebElement editBtn = driver.findElement(By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + baseName + "')]/following::div//a[contains(text(), 'Edit')]"));
        editBtn.click();

        String newBaseName = "Architecture";
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).clear();
        driver.findElement(By.name("name")).sendKeys(newBaseName);
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + newBaseName + "')]")
        ));

        WebElement deleteBtn = driver.findElement(By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + newBaseName + "')]/following::div//button[contains(text(), 'DELETE')]"));
        deleteBtn.click();
        try { driver.switchTo().alert().accept(); } catch (Exception e) {}

        wait.until(ExpectedConditions.invisibilityOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + newBaseName + "')]")
        ));
    }

    // --- IT_05 ---
    @Test
    @DisplayName("IT_05: Interdiction de suppression de colonne avec Stories")
    public void testColumnDeletionBlockedByStories() throws InterruptedException {
        driver.get(getBaseUrl() + "/boards");
        String boardName = "IT Block Del " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]"))).click();

        String colName = "ColToBlock";
        createColumnSafe(colName);

        String storyTitle = "Blocker Story";
        createStoryInBacklog(storyTitle, wait);

        WebElement story = driver.findElement(By.xpath("//div[contains(@class, 'story-card') and .//span[contains(text(), '" + storyTitle + "')]]"));
        WebElement targetList = getStoryListByColumnName(colName);

        dragAndDropStory(story, targetList);

        WebElement deleteBtn = driver.findElement(By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + colName + "')]/following::div//button[contains(text(), 'DELETE')]"));
        deleteBtn.click();

        try { driver.switchTo().alert().accept(); } catch (Exception e) {}

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("errorToast")));
        WebElement toast = driver.findElement(By.id("errorToast"));
        Assertions.assertTrue(toast.getText().contains("Cannot delete column") || toast.getText().contains("contient"), "Message d'erreur attendu");

        Assertions.assertTrue(driver.getPageSource().contains(colName));
    }

    // --- IT_06 ---
    @Test
    @DisplayName("IT_06: Blocage du Drag & Drop par la limite WIP")
    public void testWIPLimitBlockingDragAndDrop() throws InterruptedException {
        WebDriverWait wait = new WebDriverWait(driver, Duration.ofSeconds(10));

        driver.get(getBaseUrl() + "/boards");
        String boardName = "IT WIP " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();
        wait.until(ExpectedConditions.elementToBeClickable(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]"))).click();

        String colName = "Max One";
        driver.findElement(By.xpath("//a[contains(@href, '/columns/new')]")).click();
        wait.until(ExpectedConditions.visibilityOfElementLocated(By.name("name"))).sendKeys(colName);
        driver.findElement(By.name("maxStories")).clear();
        driver.findElement(By.name("maxStories")).sendKeys("1");
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + colName + "')]")
        ));

        createStoryInBacklog("Story A", wait);
        createStoryInBacklog("Story B", wait);

        WebElement targetList = getStoryListByColumnName(colName);

        // A. Déplacer Story A -> OK
        WebElement storyA = driver.findElement(By.xpath("//div[contains(@class, 'story-card') and .//span[contains(text(), 'Story A')]]"));
        dragAndDropStory(storyA, targetList);

        // Vérifier que A est bien dans la cible
        wait.until(ExpectedConditions.presenceOfElementLocated(
                By.cssSelector(".story-list[data-column-id='" + targetList.getAttribute("data-column-id") + "'] span")
        ));

        // B. Tenter Story B -> Echec
        WebElement storyB = driver.findElement(By.xpath("//div[contains(@class, 'story-card') and .//span[contains(text(), 'Story B')]]"));
        dragAndDropStory(storyB, targetList);

        wait.until(ExpectedConditions.visibilityOfElementLocated(By.id("errorToast")));
        WebElement errorToast = driver.findElement(By.id("errorToast"));
        Assertions.assertTrue(errorToast.getText().contains("rejected") || errorToast.getText().contains("limit") || errorToast.getText().contains("full"),
                "On attend un message d'erreur 'limit reached' ou 'Move rejected'");
    }
}