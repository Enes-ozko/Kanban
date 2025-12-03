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

    // Cette méthode manquait ou était mal placée dans votre version précédente
    private String getBaseUrl() {
        return "http://" + host + ":" + port;
    }

    @Test
    @DisplayName("IT_01: Le flux de création de colonne doit réussir et la colonne doit s'afficher")
    public void testColumnCreationAndDisplay() throws InterruptedException {

        System.out.println("Attente de 2 secondes pour assurer le démarrage...");
        Thread.sleep(2000);

        // --- ETAPE 1 : Créer un Board ---
        driver.get(getBaseUrl() + "/boards");

        String uniqueBoardName = "IT Board " + System.currentTimeMillis();

        // Remplissage du formulaire
        driver.findElement(By.name("name")).sendKeys(uniqueBoardName);
        driver.findElement(By.cssSelector("button[type='submit']")).click();

        // --- ETAPE 2 : Entrer dans le Board ---
        // On clique sur la carte correspondant au board créé
        WebElement boardCard = driver.findElement(
                By.xpath("//a[contains(@class, 'board-card') and .//div[contains(text(), '" + uniqueBoardName + "')]]")
        );
        boardCard.click();

        // --- ETAPE 3 : Créer la Colonne ---

        // Clic sur "Add column"
        WebElement addColumnLink = driver.findElement(
                By.xpath("//a[contains(@href, '/columns/new')]"));
        addColumnLink.click();

        final String newColumnName = "Ma Colonne Test";

        // Remplissage du formulaire
        driver.findElement(By.name("name")).sendKeys(newColumnName);

        // Soumission
        driver.findElement(By.xpath("//button[@type='submit']")).click();

        // --- ETAPE 4 : Vérification ---

        // Vérification sur board.html
        WebElement newColumnElement = driver.findElement(
                By.xpath("//div[contains(@class, 'column-title') and contains(text(), '" + newColumnName + "')]")
        );

        Assertions.assertNotNull(newColumnElement,
                "La colonne '" + newColumnName + "' n'a pas été trouvée sur la page du Board.");
    }
}