package fr.uha.ensisa.gl.GL2526.Goat.projest.controller;

import org.junit.jupiter.api.*;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeOptions;
import java.time.Duration;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public class BoardColumnCreationIT {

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
    @DisplayName("IT_01: Le flux de création de colonne doit réussir et la colonne doit s'afficher")
    public void testColumnCreationAndDisplay() throws InterruptedException {

        System.out.println("Attente de 2 secondes pour assurer le démarrage...");
        Thread.sleep(2000);

        driver.get(getBaseUrl() + "/boards");

        String uniqueBoardName = "IT Board " + System.currentTimeMillis();

        driver.findElement(By.name("name")).sendKeys(uniqueBoardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        WebElement boardCard = driver.findElement(
                By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + uniqueBoardName + "')]]")
        );
        boardCard.click();


        WebElement addColumnLink = driver.findElement(
                By.xpath("//a[contains(@href, '/columns/new')]"));
        addColumnLink.click();

        final String newColumnName = "Ma Colonne Test";

        driver.findElement(By.name("name")).sendKeys(newColumnName);

        driver.findElement(By.xpath("//button[@type='submit']")).click();

        WebElement newColumnElement = driver.findElement(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + newColumnName + "')]")
        );

        Assertions.assertNotNull(newColumnElement,
                "La colonne '" + newColumnName + "' n'a pas été trouvée sur la page du Board.");
    }

    // --- NOUVEAU TEST POUR COUVRIR EDIT & DELETE ---
    @Test
    @DisplayName("IT_02: Cycle de vie complet (Edition et Suppression) pour augmenter la couverture")
    public void testColumnLifecycle_EditAndDelete() throws InterruptedException {
        // 1. Préparation : Créer un board dédié
        driver.get(getBaseUrl() + "/boards");
        String boardName = "IT Lifecycle " + System.currentTimeMillis();
        driver.findElement(By.name("name")).sendKeys(boardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        // Entrer dans le board
        // --- CORRECTION ICI : Cibler le lien parent (a) au lieu du div interne ---
        driver.findElement(By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + boardName + "')]]")).click();

        // 2. Création d'une colonne initiale
        driver.findElement(By.xpath("//a[contains(@href, '/columns/new')]")).click();
        String colName = "ColOriginale";
        driver.findElement(By.name("name")).sendKeys(colName);
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        // 3. EDITION
        // Trouver la colonne créée
        WebElement column = driver.findElement(By.xpath("//div[contains(@class, 'column') and .//div[contains(text(), '" + colName + "')]]"));
        // Cliquer sur le bouton Edit de cette colonne
        column.findElement(By.xpath(".//a[contains(text(), 'Edit')]")).click();

        // Vérifier qu'on est sur la page d'édition
        Assertions.assertTrue(driver.getCurrentUrl().contains("/edit"), "Devrait être sur la page d'édition");

        // Changer le nom et maxStories
        WebElement nameInput = driver.findElement(By.name("name"));
        nameInput.clear();
        nameInput.sendKeys("ColModifiee");

        WebElement maxInput = driver.findElement(By.name("maxStories"));
        maxInput.clear();
        maxInput.sendKeys("5");

        driver.findElement(By.xpath("//button[@type='submit']")).click();

        Thread.sleep(500); // Petit délai pour le rechargement

        // Vérification Modifications
        String pageSource = driver.getPageSource();
        Assertions.assertTrue(pageSource.contains("ColModifiee"), "Le nom de la colonne aurait dû changer");
        Assertions.assertTrue(pageSource.contains("/ 5"), "La limite max aurait dû s'afficher (ex: '0 / 5')");

        // 4. SUPPRESSION
        // Retrouver la colonne avec le nouveau nom
        column = driver.findElement(By.xpath("//div[contains(@class, 'column') and .//div[contains(text(), 'ColModifiee')]]"));

        // Cliquer sur DELETE
        column.findElement(By.xpath(".//button[contains(text(), 'DELETE')]")).click();

        // Gérer l'alerte de confirmation (JavaScript confirm())
        try {
            driver.switchTo().alert().accept();
        } catch (Exception e) {
            // Ignorer si l'alerte n'est pas capturée (dépend du driver), mais elle devrait l'être
        }

        Thread.sleep(800);

        // Vérification Suppression
        Assertions.assertFalse(driver.getPageSource().contains("ColModifiee"), "La colonne aurait dû être supprimée du board");
    }
}