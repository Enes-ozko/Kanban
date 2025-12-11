package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import io.github.bonigarcia.wdm.WebDriverManager;
import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor; // Ajout import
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

        // --- AJOUT : Remplissage de la description à la création ---
        driver.findElement(By.id("description")).sendKeys("Description initiale");
        // -----------------------------------------------------------

        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(800);

        // Vérification présence
        assertTrue(driver.getPageSource().contains("Story Originale"),
                "La story créée devrait être visible");

        // --- AJOUT : Vérification que la description est présente dans le bouton 'View' ---
        WebElement viewBtnCreate = driver.findElement(By.cssSelector(".story-card .story-btn-view"));
        assertEquals("Description initiale", viewBtnCreate.getAttribute("data-desc"),
                "La description doit être sauvegardée à la création");
        // ---------------------------------------------------------------------------------

        WebElement editBtn = driver.findElement(By.cssSelector(".story-card .story-btn-edit"));
        editBtn.click();

        Thread.sleep(500);
        assertTrue(driver.getCurrentUrl().contains("/edit"), "Devrait être sur l'URL d'édition");

        WebElement editNameInput = driver.findElement(By.id("name")); // Ici c'était déjà bon
        editNameInput.clear();
        editNameInput.sendKeys("Story Modifiée");

        // --- AJOUT : Modification de la description ---
        WebElement editDescInput = driver.findElement(By.id("description"));
        // Vérifie d'abord que l'ancienne description est bien là
        assertEquals("Description initiale", editDescInput.getAttribute("value"));

        editDescInput.clear();
        editDescInput.sendKeys("Description mise à jour");
        // ----------------------------------------------

        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(800);

        String boardPageSource = driver.getPageSource();
        assertTrue(boardPageSource.contains("Story Modifiée"), "Nom mis à jour attendu");
        assertFalse(boardPageSource.contains("Story Originale"), "Ancien nom ne doit plus être là");

        // --- AJOUT : Vérification finale de la mise à jour de la description ---
        WebElement viewBtnUpdate = driver.findElement(By.cssSelector(".story-card .story-btn-view"));
        assertEquals("Description mise à jour", viewBtnUpdate.getAttribute("data-desc"),
                "La description modifiée doit être reflétée sur le board");
        // -----------------------------------------------------------------------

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

    // --- NOUVEAU TEST : DRAG AND DROP ---
    @Test
    @DisplayName("IT_Story_DnD: Vérifie le déplacement d'une story par Drag and Drop")
    public void testStoryMove_DragAndDrop() throws InterruptedException {
        // 1. Préparation : Créer un Board
        driver.get(getBaseUrl() + "/boards");
        String boardName = "DnD Board " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        // Entrer dans le board
        driver.findElement(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]")).click();

        // 2. Créer une Story dans la première colonne (par défaut BACKLOG)
        driver.findElement(By.xpath("//a[contains(@href, '/stories/new')]")).click();
        driver.findElement(By.name("name")).sendKeys("Story Moving");
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        Thread.sleep(1000); // Attendre affichage

        // 3. Identification des éléments
        // Colonne 1 (Source) : BACKLOG
        WebElement sourceColumnList = driver.findElement(By.xpath("(//div[contains(@class, 'story-list')])[1]"));
        // Story à bouger
        WebElement storyCard = sourceColumnList.findElement(By.xpath(".//div[contains(@class, 'story-card') and .//span[contains(text(), 'Story Moving')]]"));

        // Colonne 2 (Cible) : TODO (selon l'ordre par défaut)
        WebElement targetColumnList = driver.findElement(By.xpath("(//div[contains(@class, 'story-list')])[2]"));

        // 4. Action Drag and Drop (Simulation JS nécessaire pour HTML5 DnD)
        // Selenium Actions standard échoue souvent sur le DnD HTML5 natif car dataTransfer n'est pas accessible.
        // On utilise un script JS pour simuler l'événement drop complet.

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

        Thread.sleep(1000); // Attendre la fin de la requête fetch et le rendu DOM

        // 5. Vérification
        // La story doit maintenant être enfant de la liste de la Colonne 2
        WebElement movedStory = targetColumnList.findElement(By.xpath(".//div[contains(@class, 'story-card') and .//span[contains(text(), 'Story Moving')]]"));

        assertNotNull(movedStory, "La story aurait dû être déplacée dans la deuxième colonne");

        // Vérifier qu'elle n'est plus dans la colonne 1 (optionnel, mais robuste)
        boolean existsInSource = !sourceColumnList.findElements(By.xpath(".//div[contains(@class, 'story-card') and .//span[contains(text(), 'Story Moving')]]")).isEmpty();
        assertFalse(existsInSource, "La story ne devrait plus être dans la colonne source");
    }
}